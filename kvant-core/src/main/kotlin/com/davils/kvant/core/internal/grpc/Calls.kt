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

package com.davils.kvant.core.internal.grpc

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.protocol.Message
import io.grpc.CallOptions
import io.grpc.Channel
import io.grpc.Metadata
import io.grpc.MethodDescriptor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.channels.Channel as Inbox

private const val CANCELLED: String = "The call was cancelled by the client"

internal suspend fun unaryCall(
    channel: Channel,
    method: MethodDescriptor<ByteArray, Message>,
    request: ByteArray,
    options: CallOptions,
    headers: Metadata,
): Message = suspendCancellableCoroutine { continuation ->
    val call = channel.newCall(method, options)
    call.start(UnaryListener { outcome -> continuation.resumeWith(outcome) }, headers)
    call.request(2)
    call.sendMessage(request)
    call.halfClose()
    continuation.invokeOnCancellation { call.cancel(CANCELLED, null) }
}

internal fun serverStreamCall(
    channel: Channel,
    method: MethodDescriptor<ByteArray, Message>,
    request: ByteArray,
    options: CallOptions,
    headers: Metadata,
): Flow<Message> = flow {
    val inbox = Inbox<StreamEvent>(Inbox.UNLIMITED)
    val call = channel.newCall(method, options)
    call.start(ForwardingListener(inbox), headers)
    call.sendMessage(request)
    call.halfClose()
    call.request(1)
    var isFinished = false
    try {
        var event = inbox.receive()
        while (event is StreamEvent.Received) {
            emit(event.message)
            call.request(1)
            event = inbox.receive()
        }
        isFinished = true
        val closed = event as StreamEvent.Closed
        if (!closed.status.isOk) throw closed.status.asException(closed.trailers)
    } finally {
        if (!isFinished) call.cancel(CANCELLED, null)
    }
}

internal fun openDuplex(
    channel: Channel,
    method: MethodDescriptor<ByteArray, Message>,
    options: CallOptions,
    headers: Metadata,
): Duplex {
    val inbox = Inbox<StreamEvent>(Inbox.UNLIMITED)
    val call = channel.newCall(method, options)
    call.start(ForwardingListener(inbox), headers)
    return Duplex(call, inbox)
}
