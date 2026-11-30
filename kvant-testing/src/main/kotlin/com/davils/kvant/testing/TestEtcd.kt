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

package com.davils.kvant.testing

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.EtcdClient
import com.davils.kvant.core.config.ClientConfigurationBuilder
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.etcdClient
import com.davils.kvant.core.protocol.ChannelOpener
import com.davils.kvant.testing.internal.FakeServer
import com.davils.kvant.testing.internal.FakeState
import com.davils.kvant.testing.internal.FaultPlan
import io.grpc.Server
import io.grpc.inprocess.InProcessChannelBuilder
import io.grpc.inprocess.InProcessServerBuilder
import kotlinx.coroutines.CoroutineScope
import java.util.concurrent.atomic.AtomicLong

/**
 * An etcd in memory, served over the in-process transport of gRPC, for tests of code that uses kvant.
 *
 * It keeps revisions and their history, compaction, transactions, watches with history, leases on the time source of
 * the test, users, roles and permissions, members and maintenance, and it injects [faults]. Its clients use the same
 * codec and the same client as against a real etcd; only the transport is replaced. A test etcd is safe to use from
 * any number of threads and coroutines.
 *
 * @since 1.0.0
 */
public class TestEtcd internal constructor(builder: TestEtcdBuilder) : AutoCloseable {
    private val name: String = "kvant-test-${NAMES.incrementAndGet()}"
    private val state: FakeState = FakeState(builder.version, builder.timeSource, builder.members)
    private val plan: FaultPlan = FaultPlan()
    private val servers: Map<Endpoint, Server>

    /**
     * The members of the cluster.
     *
     * @since 1.0.0
     */
    public val members: List<TestMember>

    /**
     * The faults this etcd injects.
     *
     * @since 1.0.0
     */
    public val faults: Faults = Faults(state, plan)

    /**
     * The current revision of the store.
     *
     * @since 1.0.0
     */
    public val revision: Long get() = state.locked { state.store.revision }

    init {
        members = state.members.map { member -> TestMember(member, Endpoint.parse(member.clientUrls.first())) }
        servers = members.associate { member -> member.endpoint to started(member) }
    }

    /**
     * Creates a client of this etcd, connected to every member, such as `etcd.client(scope) { namespace("/app/") }`.
     *
     * The endpoints, the transport and the TLS are set for the block; everything else may be configured, credentials
     * included.
     *
     * @param scope the scope of the background work of the client.
     * @param configure configures the client further.
     * @return the client, which the test closes.
     * @since 1.0.0
     */
    public fun client(scope: CoroutineScope, configure: ClientConfigurationBuilder.() -> Unit = {}): EtcdClient =
        etcdClient(scope) {
            discovery { static(members.map(TestMember::endpoint)) }
            channelOpener = ChannelOpener { endpoint -> InProcessChannelBuilder.forName(channelName(endpoint)).directExecutor().build() }
            configure()
        }

    /**
     * Shuts every member down.
     *
     * @since 1.0.0
     */
    override fun close() {
        servers.values.forEach(Server::shutdownNow)
    }

    private fun started(member: TestMember): Server {
        val fake = state.members.first { candidate -> candidate.id == member.id }
        val builder = InProcessServerBuilder.forName(channelName(member.endpoint)).directExecutor()
        FakeServer(state, fake, plan).services().forEach(builder::addService)
        return builder.build().start()
    }

    private fun channelName(endpoint: Endpoint): String = "$name/${endpoint.authority}"

    private companion object {
        val NAMES: AtomicLong = AtomicLong()
    }
}
