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

package com.davils.kvant.core.lease

import kotlinx.coroutines.flow.Flow
import kotlin.time.Duration

/**
 * The leases of etcd: keys attached to a lease are deleted when it expires or is revoked.
 *
 * Every function is safe to call from any number of coroutines at once and throws
 * [com.davils.kvant.core.failure.EtcdException] when it fails.
 *
 * @since 1.0.0
 */
public interface Leases {
    /**
     * Grants a lease.
     *
     * @param ttl the time to live, from 1 second to [com.davils.kvant.core.Limits.MAX_LEASE_TTL_SECONDS], rounded up
     *   to whole seconds.
     * @param id the ID to ask for, or `0` to let etcd choose one.
     * @return the granted lease.
     * @throws com.davils.kvant.core.failure.EtcdException if the grant fails or is refused.
     * @since 1.0.0
     */
    public suspend fun grant(ttl: Duration, id: Long = 0L): LeaseGrant

    /**
     * Revokes a lease and deletes every key attached to it.
     *
     * @param id the ID of the lease.
     * @throws com.davils.kvant.core.failure.EtcdException if the lease does not exist or the call fails.
     * @since 1.0.0
     */
    public suspend fun revoke(id: Long)

    /**
     * Tells how long a lease still lives.
     *
     * @param id the ID of the lease.
     * @param isKeysReturned whether the keys attached to the lease are returned.
     * @return the remaining time to live.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun timeToLive(id: Long, isKeysReturned: Boolean = false): LeaseTimeToLive

    /**
     * Lists the IDs of every lease of the cluster.
     *
     * @return the IDs.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun leases(): List<Long>

    /**
     * Renews a lease once.
     *
     * @param id the ID of the lease.
     * @return the time to live after the renewal.
     * @throws com.davils.kvant.core.failure.EtcdException if the lease expired or the call fails.
     * @since 1.0.0
     */
    public suspend fun keepAliveOnce(id: Long): Duration

    /**
     * Keeps a lease alive while the flow is collected, renewing it after a third of its time to live has passed.
     *
     * The renewals of every lease of a client share one stream. The flow emits the time to live after every renewal and
     * fails with [com.davils.kvant.core.failure.EtcdException] carrying [com.davils.kvant.core.failure.ServerError.LEASE_NOT_FOUND]
     * once the lease is gone; when the stream breaks, it is opened again as long as the lease can still be renewed in
     * time.
     *
     * @param id the ID of the lease.
     * @return the time to live after every renewal.
     * @since 1.0.0
     */
    public fun keepAlive(id: Long): Flow<Duration>
}
