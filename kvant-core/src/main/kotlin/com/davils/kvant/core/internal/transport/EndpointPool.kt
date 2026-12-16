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

@file:OptIn(DavilsInternal::class, ExperimentalAtomicApi::class)

package com.davils.kvant.core.internal.transport

import com.davils.kontinuity.circuitbreaker.CircuitBreaker
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.concurrency.Guard
import com.davils.kore.core.concurrency.guard
import com.davils.kvant.core.Limits
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.endpoint.EndpointSelection
import io.grpc.ConnectivityState
import io.grpc.ManagedChannel
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.fetchAndIncrement
import kotlin.coroutines.resume
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

private val POLL: Duration = 100.milliseconds

private const val SUSPECT_ATTEMPTS: Int = 4
private const val GATE_TIMEOUT: String = "The member did not answer the check of its version in time"

internal class EndpointPool(private val settings: PoolSettings) {
    private val lock: Guard = guard()
    private val cursor: AtomicInt = AtomicInt(0)
    private var nodes: List<Node> = emptyList()
    private var isClosed: Boolean = false

    @Volatile
    var leader: Long = 0L

    val endpoints: List<Endpoint> get() = lock.locked { nodes.map(Node::endpoint) }

    val all: List<Node> get() = lock.locked { nodes }

    fun replace(endpoints: List<Endpoint>): Boolean {
        val wanted = endpoints.distinct().take(Limits.MAX_ENDPOINTS)
        val removed = lock.locked { swapped(wanted) }
        removed?.forEach { node -> node.channel.shutdown() }
        return removed != null
    }

    suspend fun acquire(pinned: Endpoint?, timeout: Duration, isGated: Boolean = true): Attempt? = withTimeoutOrNull(
        timeout,
    ) {
        var taken: Attempt? = null
        while (taken == null) {
            if (isGated) gatedAll(pinned)
            val candidates = ordered(pinned)
            taken = candidates.firstNotNullOfOrNull { node -> taken(node, isGated) }
            if (taken == null) awaitChange(candidates)
        }
        taken
    }

    fun fault(endpoint: Endpoint, cause: Throwable) {
        val node = lock.locked { nodes.firstOrNull { found -> found.endpoint == endpoint } } ?: return
        suspect(node)
        permitted(node)?.failed(cause)
    }

    fun suspect(node: Node) {
        node.suspectUntil = TimeSource.Monotonic.markNow() + settings.gateTimeout * SUSPECT_ATTEMPTS
    }

    fun close(): List<ManagedChannel> = lock.locked {
        isClosed = true
        val channels = nodes.map(Node::channel)
        nodes = emptyList()
        channels
    }

    private suspend fun gatedAll(pinned: Endpoint?) {
        val isLeaderUnknown = settings.selection == EndpointSelection.LEADER_PREFERRED && pinned == null
        val isLeaderFound = leader != 0L && all.any { node -> node.memberId == leader }
        if (!isLeaderUnknown || isLeaderFound) return
        val ready = all.filter { node -> node.state(isConnecting = true) == ConnectivityState.READY }
        ready.forEach { node -> isAdmitted(node) }
    }

    private fun swapped(wanted: List<Endpoint>): List<Node>? {
        val isUnchanged = wanted.isEmpty() || wanted == nodes.map(Node::endpoint)
        if (isClosed || isUnchanged) return null
        val kept = nodes.associateBy(Node::endpoint)
        nodes = wanted.map { endpoint -> kept[endpoint] ?: created(endpoint) }
        return kept.values.filter { node -> node.endpoint !in wanted }
    }

    private suspend fun taken(node: Node, isGated: Boolean): Attempt? {
        val isReady = node.state(isConnecting = true) == ConnectivityState.READY
        val isUsable = isReady && (!isGated || isAdmitted(node))
        if (!isUsable) return null
        return permitted(node)
    }

    private fun permitted(node: Node): Attempt? {
        val breaker = node.breaker ?: return Attempt(node, permit = null)
        val permit = breaker.tryAcquirePermission()
        return permit?.let { taken -> Attempt(node, taken) { settle -> observed(node, breaker, settle) } }
    }

    private fun observed(node: Node, breaker: CircuitBreaker, settle: () -> Unit) {
        val before = breaker.state
        settle()
        val after = breaker.state
        if (after != before) settings.breakerChanged(node.endpoint, after)
    }

    private suspend fun isAdmitted(node: Node): Boolean {
        node.verdict?.let { verdict -> return verdict == GateVerdict.ADMITTED }
        var isAnswered = false
        val verdict = withTimeoutOrNull(settings.gateTimeout) {
            val checked = node.gateLock.withLock {
                node.verdict ?: settings.gate(node, this@EndpointPool)?.also { found -> node.verdict = found }
            }
            isAnswered = true
            checked
        }
        if (!isAnswered) suspect(node)
        if (!isAnswered) permitted(node)?.failed(IllegalStateException(GATE_TIMEOUT))
        return verdict == GateVerdict.ADMITTED
    }

    private fun ordered(pinned: Endpoint?): List<Node> {
        val current = lock.locked { nodes }.filterNot(Node::isRefused)
        if (pinned != null) return current.filter { node -> node.endpoint == pinned }
        val [suspects, trusted] = preferred(rotated(current)).partition(Node::isSuspect)
        return trusted + suspects
    }

    private fun rotated(current: List<Node>): List<Node> {
        if (current.size < 2) return current
        val start = startOf(current)
        return current.drop(start) + current.take(start)
    }

    private fun preferred(rotated: List<Node>): List<Node> {
        if (settings.selection != EndpointSelection.LEADER_PREFERRED) return rotated
        val [leaders, others] = rotated.partition { node -> leader != 0L && node.memberId == leader }
        return leaders + others
    }

    private fun startOf(current: List<Node>): Int {
        if (settings.selection == EndpointSelection.RANDOM) return settings.entropy.nextInt(current.size)
        return Math.floorMod(cursor.fetchAndIncrement(), current.size)
    }

    private fun created(endpoint: Endpoint): Node =
        Node(endpoint = endpoint, channel = settings.opener(endpoint), breaker = settings.breaker())

    private companion object {
        val CHANGING: Set<ConnectivityState> = setOf(ConnectivityState.CONNECTING, ConnectivityState.TRANSIENT_FAILURE)

        suspend fun awaitChange(nodes: List<Node>) {
            val connecting = nodes.filter { node -> node.state(isConnecting = false) in CHANGING }
            if (connecting.isEmpty()) return delay(POLL)
            withTimeoutOrNull(POLL) {
                suspendCancellableCoroutine { continuation ->
                    val fired = AtomicBoolean(false)
                    connecting.forEach { node ->
                        node.channel.notifyWhenStateChanged(node.state(isConnecting = false)) {
                            if (fired.compareAndSet(expectedValue = false, newValue = true)) continuation.resume(Unit)
                        }
                    }
                }
            }
        }
    }
}
