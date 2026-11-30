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

package com.davils.kvant.core.internal.transport

import com.davils.krypt.tls.TlsContext
import com.davils.kvant.core.config.ClientConfiguration
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.internal.client.ChannelSource
import io.grpc.ManagedChannel
import io.grpc.netty.shaded.io.grpc.netty.NettyChannelBuilder
import io.grpc.netty.shaded.io.netty.channel.MultiThreadIoEventLoopGroup
import io.grpc.netty.shaded.io.netty.channel.nio.NioIoHandler
import io.grpc.netty.shaded.io.netty.channel.socket.nio.NioSocketChannel
import io.grpc.netty.shaded.io.netty.util.concurrent.DefaultThreadFactory
import java.net.InetSocketAddress
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import kotlin.time.Duration

private const val MAX_METADATA_BYTES: Int = 64 * 1024
private const val USER_AGENT: String = "kvant"

internal class NettyTransport(
    private val configuration: ClientConfiguration,
    tls: TlsContext?,
    private val offload: Executor,
) : ChannelSource {
    private val threads = configuration.threadFactory ?: DefaultThreadFactory("kvant-${configuration.name}-io", true)
    private val group = MultiThreadIoEventLoopGroup(configuration.ioThreads, threads, NioIoHandler.newFactory())
    private val sslContext: KryptSslContext? = tls?.let(KryptSslContext::of)

    override fun open(endpoint: Endpoint): ManagedChannel {
        val timeouts = configuration.timeouts
        val address = InetSocketAddress.createUnresolved(endpoint.host, endpoint.port.value)
        var builder = NettyChannelBuilder.forAddress(address)
        builder = builder.eventLoopGroup(group)
        builder = builder.channelType(NioSocketChannel::class.java)
        builder = builder.overrideAuthority(endpoint.authority)
        builder = builder.keepAliveTime(timeouts.keepAliveTime.inWholeMilliseconds, TimeUnit.MILLISECONDS)
        builder = builder.keepAliveTimeout(timeouts.keepAliveTimeout.inWholeMilliseconds, TimeUnit.MILLISECONDS)
        builder = builder.keepAliveWithoutCalls(false)
        builder = builder.maxInboundMessageSize(configuration.limits.maxResponseBytes)
        builder = builder.maxInboundMetadataSize(MAX_METADATA_BYTES)
        builder = builder.disableRetry()
        builder = builder.directExecutor()
        builder = builder.offloadExecutor(offload)
        builder = builder.userAgent(USER_AGENT)
        return secured(builder).build()
    }

    override fun close(grace: Duration) {
        group.shutdownGracefully(0L, grace.inWholeMilliseconds, TimeUnit.MILLISECONDS)
    }

    private fun secured(builder: NettyChannelBuilder): NettyChannelBuilder {
        val context = sslContext ?: return builder.usePlaintext()
        return builder.sslContext(context)
    }
}
