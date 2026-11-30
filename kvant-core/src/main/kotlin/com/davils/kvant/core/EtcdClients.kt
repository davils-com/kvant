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

package com.davils.kvant.core

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.krypt.primitive.Crypto
import com.davils.krypt.tls.TlsContext
import com.davils.krypt.tls.TlsRole
import com.davils.krypt.tls.tls
import com.davils.kvant.core.config.ClientConfiguration
import com.davils.kvant.core.config.ClientConfigurationBuilder
import com.davils.kvant.core.internal.client.ChannelSource
import com.davils.kvant.core.internal.client.DefaultEtcdClient
import com.davils.kvant.core.internal.transport.NettyTransport
import com.davils.kvant.core.internal.transport.OpenerSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor

private val H2: List<String> = listOf("h2")

/**
 * Creates a client of etcd v3, such as:
 * ```
 * val client = etcdClient(scope) {
 *     endpoints("https://etcd-0:2379", "https://etcd-1:2379", "https://etcd-2:2379")
 *     tls(crypto) { trust { anchors = listOf(clusterCa) } }
 *     password("billing", secret)
 *     namespace("/apps/billing/")
 * }
 * ```
 *
 * The client connects lazily and is ready to use at once. Its background work, such as keepalives, watches and the
 * discovery of members, runs in a child of [scope]; cancelling the scope cancels the client's work, but releasing its
 * connections and threads needs [EtcdClient.close] or [EtcdClient.shutdown]. Without [ClientConfigurationBuilder.tls],
 * TLS trusts the certificate authorities of the system.
 *
 * @param scope the scope of the background work of the client.
 * @param blocking the dispatcher of the blocking work of the client, such as DNS lookups and the TLS handshakes it
 *   offloads; [Dispatchers.IO] unless another is given.
 * @param configure configures the client.
 * @return the client.
 * @throws com.davils.kore.core.validation.report.ValidationException if the configuration is not valid; the report
 *   lists every violation and quotes no secret.
 * @since 1.0.0
 */
public fun etcdClient(
    scope: CoroutineScope,
    blocking: CoroutineDispatcher = Dispatchers.IO,
    configure: ClientConfigurationBuilder.() -> Unit,
): EtcdClient {
    val builder = ClientConfigurationBuilder()
    builder.configure()
    val configuration = builder.build()
    return DefaultEtcdClient(
        configuration = configuration,
        parent = scope,
        channels = channelsOf(configuration, blocking),
        blocking = blocking,
    )
}

private fun channelsOf(configuration: ClientConfiguration, blocking: CoroutineDispatcher): ChannelSource {
    configuration.channelOpener?.let { opener -> return OpenerSource(opener) }
    val isSecure = configuration.discovery.isSecure
    val tls = configuration.tls?.context ?: defaultTls(isSecure)
    return NettyTransport(configuration, tls, blocking.asExecutor())
}

private fun defaultTls(isSecure: Boolean): TlsContext? {
    if (!isSecure) return null
    return systemTls()
}

private fun systemTls(): TlsContext {
    val configuration = tls(TlsRole.Client, Crypto()) {
        applicationProtocols = H2
        trust { isSystemIncluded = true }
    }
    return TlsContext(configuration)
}
