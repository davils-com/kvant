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

import com.davils.konnect.core.port.Port
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.krypt.tls.TlsContext
import com.davils.kvant.core.EtcdClient
import com.davils.kvant.core.config.ClientConfigurationBuilder
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.endpoint.EndpointScheme
import com.davils.kvant.core.etcdClient
import com.davils.kvant.core.protocol.ChannelOpener
import com.davils.kvant.testing.internal.FakeMember
import com.davils.kvant.testing.internal.FakeServer
import com.davils.kvant.testing.internal.FakeState
import com.davils.kvant.testing.internal.FaultPlan
import com.davils.kvant.testing.internal.ServerSslContext
import io.grpc.ManagedChannel
import io.grpc.Server
import io.grpc.ServerServiceDefinition
import io.grpc.inprocess.InProcessChannelBuilder
import io.grpc.inprocess.InProcessServerBuilder
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder
import kotlinx.coroutines.CoroutineScope
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicLong
import kotlin.time.Duration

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
    private val tls: TlsContext? = builder.tls
    private val isNetworked: Boolean = builder.isServedOverNetwork || tls != null
    private val servers: List<Server>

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
        servers = state.members.map(::started)
        members = state.members.zip(servers) { member, server -> TestMember(member, endpointOf(member, server)) }
        members.forEach { member -> member.publish() }
    }

    /**
     * Creates a client of this etcd, connected to every member, such as `etcd.client(scope) { namespace("/app/") }`.
     *
     * The transport and the endpoints are set for the block, the latter with the synchronisation of the members when
     * [syncInterval] is given; everything else may be configured, credentials included.
     *
     * @param scope the scope of the background work of the client.
     * @param reached the members the client is given as its endpoints; every member unless others are given.
     * @param syncInterval how often the client lists the members to update its endpoints, or `null` for never.
     * @param configure configures the client further.
     * @return the client, which the test closes.
     * @since 1.0.0
     */
    public fun client(
        scope: CoroutineScope,
        reached: List<TestMember> = members,
        syncInterval: Duration? = null,
        configure: ClientConfigurationBuilder.() -> Unit = {},
    ): EtcdClient = etcdClient(scope) {
        discovery {
            static(reached.map(TestMember::endpoint))
            syncInterval?.let { interval -> memberSync { this.interval = interval } }
        }
        if (!isNetworked) channelOpener = ChannelOpener { endpoint -> inProcessChannel(endpoint) }
        if (isNetworked && tls == null) insecureTransport()
        configure()
    }

    /**
     * Shuts every member down.
     *
     * @since 1.0.0
     */
    override fun close() {
        servers.forEach(Server::shutdownNow)
    }

    private fun started(member: FakeMember): Server {
        val services = FakeServer(state, member, plan).services()
        if (!isNetworked) return inProcessServer(member, services)
        val builder = NettyServerBuilder.forAddress(InetSocketAddress(InetAddress.getLoopbackAddress(), 0))
        services.forEach(builder::addService)
        tls?.let { context -> builder.sslContext(ServerSslContext.of(context)) }
        return builder.build().start()
    }

    private fun inProcessServer(member: FakeMember, services: List<ServerServiceDefinition>): Server {
        val endpoint = Endpoint.parse(member.clientUrls.first())
        val builder = InProcessServerBuilder.forName(channelName(endpoint))
        builder.directExecutor()
        services.forEach(builder::addService)
        return builder.build().start()
    }

    private fun endpointOf(member: FakeMember, server: Server): Endpoint {
        if (!isNetworked) return Endpoint.parse(member.clientUrls.first())
        val scheme = EndpointScheme.HTTPS.takeIf { tls != null } ?: EndpointScheme.HTTP
        val host = LOCALHOST.takeIf { tls != null } ?: InetAddress.getLoopbackAddress().hostAddress
        return Endpoint.of(scheme, host, Port(server.port))
    }

    private fun inProcessChannel(endpoint: Endpoint): ManagedChannel {
        val builder = InProcessChannelBuilder.forName(channelName(endpoint))
        builder.directExecutor()
        return builder.build()
    }

    private fun channelName(endpoint: Endpoint): String = "$name/${endpoint.authority}"

    private companion object {
        const val LOCALHOST: String = "localhost"
        val NAMES: AtomicLong = AtomicLong()
    }
}
