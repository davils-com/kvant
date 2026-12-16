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
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.failure.StatusCode
import com.davils.kvant.core.internal.grpc.StreamEvent
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.LeaseKeepAliveRequestMessage
import com.davils.kvant.core.protocol.schema.LeaseKeepAliveResponseMessage
import com.davils.kvant.core.protocol.schema.LeaseService
import com.davils.kvant.core.telemetry.ClientEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

private val TICK: Duration = 250.milliseconds
private val REOPEN_DELAY: Duration = 500.milliseconds
private const val RENEW_FRACTION: Int = 3
private const val LOOP: String = "lease-keepalive"

internal class LeaseKeeper(
    private val invoker: Invoker,
    private val scope: CoroutineScope,
    private val reporter: Reporter,
) {
    private val lock: Mutex = Mutex()
    private val kept: MutableMap<Long, KeptLease> = mutableMapOf()
    private var pump: Job? = null

    private val open: MutableSet<Channel<Duration>> = ConcurrentHashMap.newKeySet()

    fun keepAlive(id: Long): Flow<Duration> = flow {
        val updates = Channel<Duration>(Channel.CONFLATED)
        open += updates
        register(id, updates)
        try {
            while (true) emit(updates.receive())
        } finally {
            open -= updates
            withContext(NonCancellable) { unregister(id, updates) }
        }
    }

    private suspend fun register(id: Long, updates: Channel<Duration>) {
        lock.withLock {
            kept.getOrPut(id) { KeptLease(id) }.subscribers += updates
            if (pump?.isActive != true) pump = scope.launch { reporter.guarded(LOOP, ::failAll) { pumped() } }
        }
    }

    private suspend fun unregister(id: Long, updates: Channel<Duration>) {
        lock.withLock {
            val lease = kept[id] ?: return@withLock
            lease.subscribers -= updates
            if (lease.subscribers.isEmpty()) kept -= id
        }
    }

    private suspend fun pumped() {
        while (isNeeded()) {
            val opened = try {
                invoker.duplex(LeaseService.LEASE_KEEP_ALIVE, endpoint = null)
            } catch (refused: EtcdException) {
                if (invoker.isGivenUp(refused.failure)) failAll(refused)
                null
            }
            val isStalled = opened?.let { stream -> renewing(stream) } == true
            expireOverdue()
            if (!isStalled) delay(REOPEN_DELAY)
        }
    }

    private suspend fun renewing(opened: Opened): Boolean {
        val stream = opened.stream
        val liveness = Liveness()
        return try {
            coroutineScope {
                stream.request(1)
                val reader = launch { read(opened, liveness) }
                while (reader.isActive && hasLeases() && !liveness.isStalled(stallLimit())) {
                    val due = due()
                    due.forEach { id -> stream.send(invoker.encoded(requestOf(id))) }
                    if (due.isNotEmpty()) liveness.asked()
                    expireOverdue()
                    delay(TICK)
                }
                val isStalled = liveness.isStalled(stallLimit())
                if (isStalled) stalled(opened)
                reader.cancel()
                isStalled
            }
        } finally {
            stream.cancel()
        }
    }

    private fun stalled(opened: Opened) {
        invoker.fault(opened.endpoint, EtcdException(EtcdFailure.DeadlineExceeded))
    }

    private suspend fun read(opened: Opened, liveness: Liveness) {
        var event = opened.stream.inbox.receive()
        while (event is StreamEvent.Received) {
            liveness.heard()
            renewed(event.message)
            opened.stream.request(1)
            event = opened.stream.inbox.receive()
        }
        invoker.closedFailure(event as StreamEvent.Closed, opened.token)?.let { failure -> failAll(failure) }
    }

    private suspend fun renewed(response: Message) {
        val id = response.long(LeaseKeepAliveResponseMessage.ID)
        val ttl = response.long(LeaseKeepAliveResponseMessage.TTL)
        lock.withLock {
            val lease = kept[id] ?: return@withLock
            if (ttl <= 0L) return@withLock lost(lease)
            val now = TimeSource.Monotonic.markNow()
            lease.renewAt = now + ttl.seconds / RENEW_FRACTION
            lease.expiresAt = now + ttl.seconds
            lease.ttl = ttl.seconds
            lease.subscribers.forEach { subscriber -> subscriber.trySend(ttl.seconds) }
        }
    }

    private suspend fun due(): List<Long> = lock.withLock {
        val due = kept.values.filter(KeptLease::isDue)
        due.forEach { lease -> lease.renewAt = TimeSource.Monotonic.markNow() + TICK * RENEW_FRACTION }
        due.map(KeptLease::id)
    }

    private suspend fun expireOverdue() {
        lock.withLock { kept.values.filter(KeptLease::isExpired).forEach(::lost) }
    }

    private fun lost(lease: KeptLease) {
        kept -= lease.id
        val failure = EtcdException(EtcdFailure.Server(ServerError.LEASE_NOT_FOUND, StatusCode.NOT_FOUND))
        lease.subscribers.forEach { subscriber -> subscriber.close(failure) }
        reporter.publish { ClientEvent.LeaseLost(reporter.client, lease.id) }
        reporter.log.leaseLost(lease.id)
    }

    fun closeAll(failure: EtcdException) {
        open.forEach { updates -> updates.close(failure) }
    }

    private suspend fun failAll(failure: Throwable) {
        lock.withLock {
            kept.values.forEach { lease -> lease.subscribers.forEach { subscriber -> subscriber.close(failure) } }
            kept.clear()
        }
    }

    private suspend fun stallLimit(): Duration = lock.withLock {
        kept.values.fold(invoker.attemptTimeout) { limit, lease -> minOf(a = limit, b = lease.ttl / RENEW_FRACTION) }
    }

    private suspend fun hasLeases(): Boolean = lock.withLock { kept.isNotEmpty() }

    private suspend fun isNeeded(): Boolean = lock.withLock {
        val isNeeded = kept.isNotEmpty()
        if (!isNeeded) pump = null
        isNeeded
    }

    private companion object {
        fun requestOf(id: Long): Message = message(
            LeaseKeepAliveRequestMessage,
        ) { set(LeaseKeepAliveRequestMessage.ID, id) }
    }
}
