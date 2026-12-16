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

package com.davils.kvant.concurrency

import com.davils.kvant.concurrency.internal.CoordinationLog
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.namespace.Namespace
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.time.Duration

/**
 * A lease that the client keeps alive for as long as the session lasts, which every lock, election and barrier of
 * the session ties its keys to.
 *
 * When the client cannot renew the lease in time, etcd deletes those keys and the session is done: [isDone] turns
 * `true` and [awaitDone] returns. Closing the session revokes the lease, which frees every lock it held at once.
 *
 * @property namespace where the keys of the session live.
 * @property lease the id of the lease.
 * @property ttl the time to live of the lease.
 * @since 1.0.0
 */
@OptIn(ExperimentalAtomicApi::class)
public class Session internal constructor(
    public val namespace: Namespace,
    public val lease: Long,
    public val ttl: Duration,
    private val keeper: Job,
    private val closeTimeout: Duration,
    private val log: CoordinationLog,
) {
    private val closed: AtomicBoolean = AtomicBoolean(false)

    /**
     * Whether the lease is no longer kept alive, because the session was closed or the lease was lost.
     *
     * @since 1.0.0
     */
    public val isDone: Boolean get() = keeper.isCompleted

    /**
     * Waits until the session is done.
     *
     * @since 1.0.0
     */
    public suspend fun awaitDone() {
        keeper.join()
    }

    /**
     * Stops renewing the lease without revoking it, so that its keys live on until the lease expires.
     *
     * @since 1.0.0
     */
    public fun orphan() {
        keeper.cancel()
    }

    /**
     * Stops renewing the lease and revokes it, which deletes every key of the session; a second call does nothing.
     *
     * A lease that etcd lost already or that cannot be revoked within the close timeout simply expires.
     *
     * @since 1.0.0
     */
    public suspend fun close() {
        if (!closed.compareAndSet(expectedValue = false, newValue = true)) return
        withContext(NonCancellable) {
            keeper.cancelAndJoin()
            withTimeoutOrNull(closeTimeout) { revoked() }
            log.sessionClosed(lease)
        }
    }

    /**
     * Shows the session by its lease.
     *
     * @return the session as text.
     * @since 1.0.0
     */
    override fun toString(): String = "Session(lease=$lease, ttl=$ttl, isDone=$isDone)"

    private suspend fun revoked() {
        try {
            namespace.leases.revoke(lease)
        } catch (_: EtcdException) {
            return
        }
    }
}
