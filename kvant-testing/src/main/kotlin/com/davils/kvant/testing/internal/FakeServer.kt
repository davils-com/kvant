/*
 * Copyright 2026 Davils
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

@file:OptIn(DavilsInternal::class)

package com.davils.kvant.testing.internal

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.MessageCodec
import com.davils.kvant.core.protocol.Rpc
import com.davils.kvant.core.protocol.RpcKind
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.CompactionRequestMessage
import com.davils.kvant.core.protocol.schema.KvService
import com.davils.kvant.core.protocol.schema.LeaseKeepAliveRequestMessage
import com.davils.kvant.core.protocol.schema.LeaseKeepAliveResponseMessage
import com.davils.kvant.core.protocol.schema.LeaseService
import com.davils.kvant.core.protocol.schema.MaintenanceService
import com.davils.kvant.core.protocol.schema.WatchService
import io.grpc.Metadata
import io.grpc.MethodDescriptor
import io.grpc.ServerCall
import io.grpc.ServerCallHandler
import io.grpc.ServerServiceDefinition
import io.grpc.Status

private val TOKEN: Metadata.Key<String> = Metadata.Key.of("token", Metadata.ASCII_STRING_MARSHALLER)
private val HAS_LEADER: Metadata.Key<String> = Metadata.Key.of("hasleader", Metadata.ASCII_STRING_MARSHALLER)
private val DOWN: Status = Status.UNAVAILABLE.withDescription("connection refused")

internal class FakeServer(
    private val state: FakeState,
    private val member: FakeMember,
    private val faults: FaultPlan,
) {
    private val codec: MessageCodec = MessageCodec()
    private val admin: FakeAdmin = FakeAdmin(state, member)

    fun services(): List<ServerServiceDefinition> {
        val handlers = mutableMapOf<Rpc, ServerCallHandler<Message, Message>>()
        unaryKv(handlers)
        admin.unary().forEach { (rpc, handle) -> handlers[rpc] = UnaryHandler(rpc, handle) }
        handlers[MaintenanceService.SNAPSHOT] = UnaryHandler(
            MaintenanceService.SNAPSHOT,
        ) { _, caller -> admin.snapshot(caller) }
        handlers[WatchService.WATCH] = WatchHandler()
        handlers[LeaseService.LEASE_KEEP_ALIVE] = KeepAliveHandler()
        return handlers.entries.groupBy { (rpc, _) -> rpc.service }.map { (service, entries) ->
            val builder = ServerServiceDefinition.builder(service)
            entries.forEach { (rpc, handler) -> builder.addMethod(descriptorOf(rpc), handler) }
            builder.build()
        }
    }

    private fun unaryKv(handlers: MutableMap<Rpc, ServerCallHandler<Message, Message>>) {
        handlers[KvService.RANGE] = UnaryHandler(KvService.RANGE) { request, caller -> state.kv.range(request, caller) }
        handlers[KvService.PUT] = UnaryHandler(KvService.PUT) { request, caller -> state.kv.put(request, caller) }
        handlers[KvService.DELETE_RANGE] = UnaryHandler(KvService.DELETE_RANGE) { request, caller ->
            state.kv.delete(request, caller)
        }
        handlers[KvService.TXN] = UnaryHandler(KvService.TXN) { request, caller -> state.kv.txn(request, caller) }
        handlers[KvService.COMPACT] = UnaryHandler(KvService.COMPACT) { request, caller ->
            state.auth.checkAdmin(caller)
            state.kv.compact(request)
        }
    }

    private fun descriptorOf(rpc: Rpc): MethodDescriptor<Message, Message> {
        val type = when (rpc.kind) {
            RpcKind.UNARY -> MethodDescriptor.MethodType.UNARY
            RpcKind.SERVER_STREAMING -> MethodDescriptor.MethodType.SERVER_STREAMING
            RpcKind.BIDI_STREAMING -> MethodDescriptor.MethodType.BIDI_STREAMING
        }
        val builder = MethodDescriptor.newBuilder(
            ServerMarshaller(rpc.request, codec),
            ServerMarshaller(rpc.response, codec),
        )
        builder.setType(type)
        builder.setFullMethodName(rpc.fullName)
        return builder.build()
    }

    private fun planned(rpc: Rpc, caller: Caller): PlannedFailure? {
        if (member.isDown) return PlannedFailure(method = null, status = DOWN, remaining = 1)
        val isLeaderless = caller.isLeaderRequired && state.leader == 0L
        val leaderless = PlannedFailure(
            method = null,
            status = FakeFailure.of(ServerError.NO_LEADER).status,
            remaining = 1,
        )
        return faults.next(rpc.fullName) ?: leaderless.takeIf { isLeaderless }
    }

    private fun refusal(rpc: Rpc, caller: Caller): Status? = planned(rpc, caller)?.status

    private fun callerOf(headers: Metadata): Caller = Caller(headers.get(TOKEN), headers.get(HAS_LEADER) == "true")

    private inner class UnaryHandler(
        private val rpc: Rpc,
        private val handle: (Message, Caller) -> Any,
    ) : ServerCallHandler<Message, Message> {
        override fun startCall(call: ServerCall<Message, Message>, headers: Metadata): ServerCall.Listener<Message> {
            val caller = callerOf(headers)
            call.request(2)
            return object : ServerCall.Listener<Message>() {
                private val requests: MutableList<Message> = mutableListOf()

                override fun onMessage(message: Message) {
                    requests += message
                }

                override fun onHalfClose() {
                    if (!member.isFrozen) answered(call, caller, requests.single())
                }
            }
        }

        private fun answered(call: ServerCall<Message, Message>, caller: Caller, request: Message) {
            val planned = planned(rpc, caller)
            if (planned != null) return failed(call, planned)
            val outcome = try {
                state.locked {
                    state.expireLeases()
                    handle(request, caller)
                }
            } catch (failure: FakeFailure) {
                return call.close(failure.status, Metadata())
            }
            call.sendHeaders(Metadata())
            val responses = (outcome as? List<*>)?.filterIsInstance<Message>() ?: listOf(outcome as Message)
            responses.forEach(call::sendMessage)
            call.close(Status.OK, Metadata())
        }
    }

    private fun failed(call: ServerCall<Message, Message>, planned: PlannedFailure) {
        if (planned.kind == FaultKind.CORRUPT) return corrupted(call)
        if (planned.kind == FaultKind.FAIL) call.close(planned.status, Metadata())
    }

    private inner class WatchHandler : ServerCallHandler<Message, Message> {
        override fun startCall(call: ServerCall<Message, Message>, headers: Metadata): ServerCall.Listener<Message> {
            val caller = callerOf(headers)
            val stream = FakeWatchStream(
                state = state,
                call = call,
                memberId = member.id,
                caller = caller,
                isFrozen = { member.isFrozen },
            )
            val refused = refusal(WatchService.WATCH, caller)
            call.sendHeaders(Metadata())
            if (refused != null) {
                call.close(refused, Metadata())
                return object : ServerCall.Listener<Message>() {}
            }
            state.streams += stream
            call.request(1)
            return object : ServerCall.Listener<Message>() {
                override fun onMessage(message: Message) {
                    if (member.isDown) return stream.closed(DOWN)
                    if (!member.isFrozen) stream.received(message)
                    call.request(1)
                }

                override fun onHalfClose() {
                    state.streams -= stream
                    stream.closed(Status.OK)
                }

                override fun onCancel() {
                    state.streams -= stream
                }
            }
        }
    }

    private inner class KeepAliveHandler : ServerCallHandler<Message, Message> {
        private fun closed(call: ServerCall<Message, Message>, status: Status) {
            if (state.keepAlives.remove(call)) call.close(status, Metadata())
        }

        override fun startCall(call: ServerCall<Message, Message>, headers: Metadata): ServerCall.Listener<Message> {
            val caller = callerOf(headers)
            val refused = refusal(LeaseService.LEASE_KEEP_ALIVE, caller) ?: authFailure(caller)
            call.sendHeaders(Metadata())
            if (refused != null) {
                call.close(refused, Metadata())
                return object : ServerCall.Listener<Message>() {}
            }
            state.keepAlives += call
            call.request(1)
            return object : ServerCall.Listener<Message>() {
                override fun onMessage(message: Message) {
                    if (member.isDown) return closed(call, DOWN)
                    if (!member.isFrozen) call.sendMessage(renewed(message.long(LeaseKeepAliveRequestMessage.ID)))
                    call.request(1)
                }

                override fun onHalfClose() {
                    closed(call, Status.OK)
                }

                override fun onCancel() {
                    state.keepAlives -= call
                }
            }
        }

        private fun renewed(id: Long): Message = state.locked {
            state.expireLeases()
            val lease = state.leases.renew(id)
            message(LeaseKeepAliveResponseMessage) {
                set(LeaseKeepAliveResponseMessage.HEADER, state.header(member.id))
                set(LeaseKeepAliveResponseMessage.ID, id)
                set(LeaseKeepAliveResponseMessage.TTL, lease?.granted ?: 0L)
            }
        }
    }

    private fun corrupted(call: ServerCall<Message, Message>) {
        call.sendHeaders(Metadata())
        call.sendMessage(message(CompactionRequestMessage) { set(CompactionRequestMessage.REVISION, 1L) })
        call.close(Status.OK, Metadata())
    }

    private fun authFailure(caller: Caller): Status? = try {
        state.locked { state.auth.userOf(caller) }
        null
    } catch (failure: FakeFailure) {
        failure.status
    }
}
