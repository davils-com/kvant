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

package com.davils.kvant.core.internal.client

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.validation.violation.ViolationCode
import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.config.LimitSettings
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.failure.StatusCode
import com.davils.kvant.core.internal.grpc.Duplex
import com.davils.kvant.core.internal.grpc.StreamEvent
import com.davils.kvant.core.internal.mapping.eventOf
import com.davils.kvant.core.internal.mapping.headerOf
import com.davils.kvant.core.internal.mapping.toMessage
import com.davils.kvant.core.kv.ResponseHeader
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.WatchCancelRequestMessage
import com.davils.kvant.core.protocol.schema.WatchProgressRequestMessage
import com.davils.kvant.core.protocol.schema.WatchRequestMessage
import com.davils.kvant.core.protocol.schema.WatchResponseMessage
import com.davils.kvant.core.protocol.schema.WatchService
import com.davils.kvant.core.telemetry.ClientEvent
import com.davils.kvant.core.watch.WatchResponse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.ClosedSendChannelException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private const val BROADCAST: Long = -1L
private const val ETCD_PREFIX: String = "etcdserver: "
private const val DESCRIPTION: String = "desc = "
private val REOPEN_DELAY: Duration = 250.milliseconds
private const val LOOP: String = "watch"

internal class WatchStream(
    private val invoker: Invoker,
    private val scope: CoroutineScope,
    private val limits: LimitSettings,
    private val reporter: Reporter,
) {
    private val lock: Mutex = Mutex()
    private val subscriptions: MutableMap<Long, Subscription> = mutableMapOf()
    private var lastId: Long = 0L
    private var current: Duplex? = null
    private var currentToken: String? = null
    private val creating: ArrayDeque<Long> = ArrayDeque()
    private val progress: ArrayDeque<Boolean> = ArrayDeque()
    private var job: Job? = null

    suspend fun add(subscription: Subscription) {
        lock.withLock {
            if (subscriptions.size >= limits.maxWatchesPerStream) {
                return@withLock subscription.outbox.close(refused(ClientViolationCodes.TOO_MANY_WATCHES))
            }
            lastId += 1
            subscription.id = lastId
            val create = encodedOrNull(createOf(subscription)) ?: return@withLock subscription.outbox.close(tooLarge())
            subscriptions[lastId] = subscription
            current?.let { stream ->
                stream.send(create)
                creating.addLast(lastId)
            }
            if (job?.isActive != true) job = scope.launch { reporter.guarded(LOOP, ::failAll) { streaming() } }
        }
    }

    suspend fun remove(subscription: Subscription) {
        lock.withLock {
            if (subscriptions.remove(subscription.id) == null) return@withLock
            val stream = current ?: return@withLock
            if (subscriptions.isEmpty()) return@withLock stream.cancel()
            stream.send(invoker.encoded(cancelOf(subscription.id)))
        }
    }

    suspend fun requestProgress() {
        lock.withLock {
            val isSent = current?.send(invoker.encoded(PROGRESS)) == true
            if (isSent) progress.addLast(true)
        }
    }

    suspend fun failAll(failure: Throwable) {
        lock.withLock {
            subscriptions.values.forEach { subscription -> subscription.outbox.close(failure) }
            subscriptions.clear()
        }
    }

    private suspend fun streaming() {
        while (isNeeded()) {
            val opened = try {
                invoker.duplex(WatchService.WATCH, endpoint = null)
            } catch (refused: EtcdException) {
                if (invoker.isGivenUp(refused.failure)) failAll(refused)
                null
            }
            if (opened != null) brokenOrNull(opened)?.let { broken -> failAll(broken) }
            delay(REOPEN_DELAY)
        }
    }

    private suspend fun brokenOrNull(opened: Opened): EtcdException? = try {
        followed(opened)
        null
    } catch (broken: EtcdException) {
        broken
    }

    private suspend fun followed(opened: Opened) {
        val stream = opened.stream
        try {
            resumed(opened)
            stream.request(1)
            val probe = WatchProbe(invoker = invoker, opened = opened, ask = ::askedProgress)
            coroutineScope {
                val prober = launch { probe.run() }
                val closed = read(stream, probe.liveness)
                prober.cancel()
                judged(closed, opened.token)
            }
        } finally {
            withContext(NonCancellable) { lock.withLock { current = null } }
            stream.cancel()
        }
    }

    private suspend fun resumed(opened: Opened) {
        val stream = opened.stream
        lock.withLock {
            current = stream
            currentToken = opened.token
            creating.clear()
            progress.clear()
            val resumed = subscriptions.values.count(Subscription::isCreated)
            if (resumed > 0) reporter.log.watchStreamOpened(opened.endpoint, resumed)
            subscriptions.values.forEach { subscription ->
                if (subscription.isCreated) {
                    reporter.publish { ClientEvent.WatchResumed(reporter.client, subscription.next) }
                }
                subscription.isCreated = false
                subscription.pending.clear()
                stream.send(invoker.encoded(createOf(subscription)))
                creating.addLast(subscription.id)
            }
        }
    }

    private suspend fun askedProgress(stream: Duplex) {
        lock.withLock {
            val isSent = stream.send(invoker.encoded(PROGRESS))
            if (isSent) progress.addLast(false)
        }
    }

    private suspend fun read(stream: Duplex, liveness: Liveness): StreamEvent.Closed {
        var event = stream.inbox.receive()
        while (event is StreamEvent.Received) {
            liveness.heard()
            dispatched(event.message)
            stream.request(1)
            event = stream.inbox.receive()
        }
        return event as StreamEvent.Closed
    }

    private suspend fun judged(closed: StreamEvent.Closed, token: String?) {
        invoker.closedFailure(closed, token)?.let { failure -> failAll(failure) }
    }

    private suspend fun dispatched(response: Message) {
        val id = response.long(WatchResponseMessage.WATCH_ID)
        val header = headerOf(response.child(WatchResponseMessage.HEADER))
        if (id == BROADCAST && response.bool(WatchResponseMessage.CREATED)) return refusedCreation(response)
        if (id == BROADCAST) return progressed(WatchResponse(header, emptyList()))
        val subscription = lock.withLock { subscriptions[id] }
        subscription?.let { found -> handled(found, response, header) }
    }

    private suspend fun handled(subscription: Subscription, response: Message, header: ResponseHeader) {
        val isCanceled = response.bool(WatchResponseMessage.CANCELED)
        val isCreated = response.bool(WatchResponseMessage.CREATED)
        if (isCanceled) return canceled(subscription, response)
        if (isCreated) return created(subscription, header.revision)
        received(subscription, response, header)
    }

    private suspend fun received(subscription: Subscription, response: Message, header: ResponseHeader) {
        val incoming = response.messages(WatchResponseMessage.EVENTS)
        if (subscription.pending.size + incoming.size > limits.maxFragmentEvents) return overflowed(subscription)
        subscription.pending += incoming
        if (response.bool(WatchResponseMessage.FRAGMENT)) return
        val events = subscription.pending.map(subscription.space::eventOf)
        subscription.pending.clear()
        delivered(subscription, WatchResponse(header, events), header.revision)
    }

    private suspend fun overflowed(subscription: Subscription) {
        subscription.pending.clear()
        subscription.outbox.close(EtcdException(EtcdFailure.Malformed))
        remove(subscription)
    }

    private suspend fun created(subscription: Subscription, revision: Long) {
        lock.withLock {
            creating.remove(subscription.id)
            subscription.isCreated = true
            if (subscription.next == 0L) subscription.next = revision + 1
        }
    }

    private suspend fun canceled(subscription: Subscription, response: Message) {
        val compactRevision = response.long(WatchResponseMessage.COMPACT_REVISION)
        val reason = reasonOf(response.string(WatchResponseMessage.CANCEL_REASON))
        if (isStaleToken(reason) && invoker.tokens.isRenewable) return renewed()
        if (compactRevision > 0L) reporter.log.watchCompacted(compactRevision)
        val failure = EtcdFailure.Compacted(compactRevision).takeIf { compactRevision > 0L }
            ?: EtcdFailure.Server(reason, StatusCode.CANCELLED)
        lock.withLock {
            subscriptions.remove(subscription.id)
            creating.remove(subscription.id)
        }
        subscription.outbox.close(EtcdException(failure))
    }

    private suspend fun refusedCreation(response: Message) {
        val refused = lock.withLock { creating.removeFirstOrNull()?.let(subscriptions::get) }
        refused?.let { subscription -> canceled(subscription, response) }
    }

    private suspend fun renewed() {
        lock.withLock {
            currentToken?.let(invoker.tokens::invalidate)
            current?.cancel()
        }
    }

    private fun encodedOrNull(request: Message): ByteArray? = try {
        invoker.encoded(request)
    } catch (_: EtcdException) {
        null
    }

    private suspend fun delivered(subscription: Subscription, response: WatchResponse, revision: Long) {
        val fresh = response.events.filter { event -> event.kv.modRevision >= subscription.next }
        val isProgress = response.events.isEmpty()
        if (fresh.isEmpty() && !isProgress) return
        val last = fresh.lastOrNull()?.kv
        subscription.next = last?.run { modRevision + 1 } ?: maxOf(a = subscription.next, b = revision + 1)
        sent(subscription, WatchResponse(response.header, fresh))
    }

    private suspend fun progressed(response: WatchResponse) {
        val isAsked = lock.withLock { progress.removeFirstOrNull() } != false
        if (isAsked) broadcast(response)
    }

    private suspend fun broadcast(response: WatchResponse) {
        val targets = lock.withLock { subscriptions.values.filter(Subscription::isCreated) }
        targets.forEach { subscription -> delivered(subscription, response, response.header.revision) }
    }

    private suspend fun sent(subscription: Subscription, response: WatchResponse) {
        try {
            subscription.outbox.send(response)
        } catch (_: ClosedSendChannelException) {
            remove(subscription)
        }
    }

    private suspend fun isNeeded(): Boolean = lock.withLock {
        val isNeeded = subscriptions.isNotEmpty()
        if (!isNeeded) job = null
        isNeeded
    }

    private companion object {
        val PROGRESS: Message = message(WatchRequestMessage) {
            set(WatchRequestMessage.PROGRESS_REQUEST, message(WatchProgressRequestMessage))
        }

        fun createOf(subscription: Subscription): Message = message(WatchRequestMessage) {
            val create = subscription.spec.toMessage(
                space = subscription.space,
                watchId = subscription.id,
                startAt = subscription.next,
            )
            set(WatchRequestMessage.CREATE_REQUEST, create)
        }

        fun cancelOf(id: Long): Message = message(WatchRequestMessage) {
            set(
                WatchRequestMessage.CANCEL_REQUEST,
                message(WatchCancelRequestMessage) { set(WatchCancelRequestMessage.WATCH_ID, id) },
            )
        }

        fun refused(code: ViolationCode): EtcdException = EtcdException(EtcdFailure.Refused(code))

        fun tooLarge(): EtcdException = refused(ClientViolationCodes.REQUEST_TOO_LARGE)

        fun reasonOf(reason: String): ServerError {
            val text = reason.substringAfterLast(DESCRIPTION)
            val named = listOf(text, ETCD_PREFIX + text).map(ServerError::of)
            return named.firstOrNull { error -> error != ServerError.UNRECOGNIZED } ?: ServerError.WATCH_CANCELED
        }
    }
}
