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

package com.davils.kvant.core

import com.davils.kollect.core.health.HealthIndicator
import com.davils.kvant.core.auth.Auth
import com.davils.kvant.core.cluster.Cluster
import com.davils.kvant.core.config.ClientConfiguration
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.maintenance.Maintenance
import com.davils.kvant.core.namespace.Namespace

/**
 * A client of etcd v3, created by [etcdClient].
 *
 * A client connects lazily: creating it opens nothing, and the first call connects to a member. It keeps one
 * connection per member, shares it between every call, watch and lease of the client, and is safe to use from any
 * number of coroutines at once. Its background work runs in a child of the scope it was created with and its event
 * loop in threads of its own, which it releases when it closes. It reports through its
 * [com.davils.kvant.core.telemetry.Telemetry], logs through [ClientConfiguration.logger] and hands the unexpected
 * failures of its background loops to [ClientConfiguration.failures].
 *
 * The [prefix] of a client is its configured namespace, so code given a client sees only that part of the store.
 *
 * @since 1.0.0
 */
public interface EtcdClient : Namespace, AutoCloseable {
    /**
     * The configuration the client was created with.
     *
     * @since 1.0.0
     */
    override val configuration: ClientConfiguration

    /**
     * The endpoints the client currently uses, discovered or given.
     *
     * @since 1.0.0
     */
    public val endpoints: List<Endpoint>

    /**
     * The membership of the cluster.
     *
     * @since 1.0.0
     */
    public val cluster: Cluster

    /**
     * The maintenance of the members.
     *
     * @since 1.0.0
     */
    public val maintenance: Maintenance

    /**
     * The users, roles and permissions.
     *
     * @since 1.0.0
     */
    public val auth: Auth

    /**
     * Whether the client was closed.
     *
     * @since 1.0.0
     */
    public val isClosed: Boolean

    /**
     * A health indicator of Kollect that reports the client up while a member with a leader answers, degraded while
     * an alarm is raised and down otherwise.
     *
     * @return the indicator.
     * @since 1.0.0
     */
    public fun healthIndicator(): HealthIndicator

    /**
     * Closes the client gracefully: refuses new calls, ends its watches and keepalives, waits up to the close timeout
     * for the calls in flight and then releases its connections and threads. Closing twice does nothing.
     *
     * @since 1.0.0
     */
    public suspend fun shutdown()

    /**
     * Closes the client at once: cancels every call, watch and keepalive and releases its connections and threads
     * without waiting. Closing twice does nothing.
     *
     * @since 1.0.0
     */
    override fun close()
}
