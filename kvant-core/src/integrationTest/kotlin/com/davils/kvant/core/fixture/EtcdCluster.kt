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

package com.davils.kvant.core.fixture

import com.davils.kvant.core.EtcdClient
import com.davils.kvant.core.config.ClientConfigurationBuilder
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.etcdClient
import kotlinx.coroutines.CoroutineScope
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.Network
import org.testcontainers.containers.wait.strategy.Wait
import org.testcontainers.images.builder.Transferable
import org.testcontainers.lifecycle.Startables
import org.testcontainers.utility.DockerImageName
import java.time.Duration

val VERSIONS: List<String> = listOf("v3.5.36", "v3.6.17", "v3.7.4")
const val OLD_VERSION: String = "v3.4.45"

private const val IMAGE: String = "gcr.io/etcd-development/etcd"
private const val PEER_PORT: Int = 2380
private const val PEER_SCHEME: String = "http"
private const val CERTS: String = "/etc/etcd"
private const val READY: String = ".*ready to serve client requests.*"
private val STARTUP: Duration = Duration.ofMinutes(2)

class EtcdCluster(val version: String, val nodes: List<EtcdNode>, private val network: Network, val isSecure: Boolean) :
    AutoCloseable {
    val endpoints: List<Endpoint> get() = nodes.map(EtcdNode::endpoint)

    fun client(scope: CoroutineScope, configure: ClientConfigurationBuilder.() -> Unit = {}): EtcdClient {
        val reached = endpoints
        val isPlaintext = !isSecure
        return etcdClient(scope) {
            discovery { static(reached) }
            if (isPlaintext) insecureTransport()
            configure()
        }
    }

    override fun close() {
        nodes.forEach { node -> node.container.stop() }
        network.close()
    }

    override fun toString(): String = "EtcdCluster($version, ${nodes.size} members)"
}

fun etcdCluster(
    version: String,
    size: Int = 1,
    tls: ServerTls? = null,
    flags: List<String> = emptyList(),
): EtcdCluster {
    val network = Network.newNetwork()
    val names = List(size) { index -> "etcd-$index" }
    val initial = names.joinToString(separator = ",") { name -> "$name=$PEER_SCHEME://$name:$PEER_PORT" }
    val scheme = "https".takeIf { tls != null } ?: "http"
    val nodes = names.map { name ->
        val settings = NodeSettings(name = name, initial = initial, scheme = scheme, flags = flags + tlsFlags(tls))
        val container = containerOf(version = version, network = network, settings = settings, tls = tls)
        EtcdNode(name, container, scheme)
    }
    Startables.deepStart(nodes.map(EtcdNode::container)).join()
    return EtcdCluster(version = version, nodes = nodes, network = network, isSecure = tls != null)
}

private fun containerOf(
    version: String,
    network: Network,
    settings: NodeSettings,
    tls: ServerTls?,
): GenericContainer<*> {
    val container = GenericContainer(DockerImageName.parse("$IMAGE:$version"))
    container.withNetwork(network)
    container.withNetworkAliases(settings.name)
    container.withExposedPorts(CLIENT_PORT)
    container.waitingFor(Wait.forLogMessage(READY, 1).withStartupTimeout(STARTUP))
    container.withCommand(commandOf(settings).joinToString(separator = " "))
    tls?.let { secured ->
        container.withCopyToContainer(Transferable.of(secured.certificate), "$CERTS/server.crt")
        container.withCopyToContainer(Transferable.of(secured.key), "$CERTS/server.key")
        container.withCopyToContainer(Transferable.of(secured.authority), "$CERTS/ca.crt")
    }
    return container
}

private fun commandOf(settings: NodeSettings): List<String> = listOf(
    "/usr/local/bin/etcd",
    "--name=${settings.name}",
    "--data-dir=/var/lib/etcd",
    "--listen-client-urls=${settings.scheme}://0.0.0.0:$CLIENT_PORT",
    "--advertise-client-urls=${settings.scheme}://localhost:$CLIENT_PORT",
    "--listen-peer-urls=http://0.0.0.0:$PEER_PORT",
    "--initial-advertise-peer-urls=$PEER_SCHEME://${settings.name}:$PEER_PORT",
    "--initial-cluster=${settings.initial}",
    "--initial-cluster-state=new",
) +
    settings.flags

private fun tlsFlags(tls: ServerTls?): List<String> {
    val secured = tls ?: return emptyList()
    val files = listOf("--cert-file=$CERTS/server.crt", "--key-file=$CERTS/server.key")
    val trustingClients = listOf("--trusted-ca-file=$CERTS/ca.crt", "--client-cert-auth")
    return files + trustingClients.takeIf { secured.isClientAuthRequired }.orEmpty()
}
