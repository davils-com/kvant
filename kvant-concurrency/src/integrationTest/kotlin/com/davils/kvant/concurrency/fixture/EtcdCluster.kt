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

package com.davils.kvant.concurrency.fixture

import com.davils.kvant.core.EtcdClient
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.etcdClient
import kotlinx.coroutines.CoroutineScope
import org.testcontainers.DockerClientFactory
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.Network
import org.testcontainers.containers.wait.strategy.Wait
import org.testcontainers.lifecycle.Startables
import org.testcontainers.utility.DockerImageName
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

val VERSIONS: List<String> = listOf("v3.5.36", "v3.6.17", "v3.7.4")

private const val CLIENT_PORT: Int = 2379
private const val PEER_PORT: Int = 2380
private const val PEER_SCHEME: String = "http"

private val perAttempt: Duration = 1500.milliseconds

class EtcdCluster(private val network: Network, val containers: List<GenericContainer<*>>) : AutoCloseable {
    private val urls: List<String> get() = containers.map(::urlOf)

    fun client(scope: CoroutineScope): EtcdClient {
        val reached = urls
        return etcdClient(scope) {
            discovery { static(reached.map(Endpoint::parse)) }
            insecureTransport()
            timeouts {
                call = 5.seconds
                attempt = perAttempt
            }
        }
    }

    fun pause(index: Int) {
        val command = docker().pauseContainerCmd(containers[index].containerId)
        command.exec()
    }

    fun unpause(index: Int) {
        val command = docker().unpauseContainerCmd(containers[index].containerId)
        command.exec()
    }

    private fun docker() = DockerClientFactory.instance().client()

    override fun close() {
        containers.forEach(GenericContainer<*>::stop)
        network.close()
    }
}

fun etcdCluster(version: String, size: Int): EtcdCluster {
    val network = Network.newNetwork()
    val names = List(size) { index -> "etcd-$index" }
    val initial = names.joinToString(separator = ",") { name -> "$name=$PEER_SCHEME://$name:$PEER_PORT" }
    val containers = names.map { name ->
        val container = GenericContainer(DockerImageName.parse("gcr.io/etcd-development/etcd:$version"))
        container.withNetwork(network)
        container.withNetworkAliases(name)
        container.withExposedPorts(CLIENT_PORT)
        container.waitingFor(Wait.forLogMessage(".*ready to serve client requests.*", 1))
        container.withCommand(
            "/usr/local/bin/etcd",
            "--name=$name",
            "--data-dir=/var/lib/etcd",
            "--listen-client-urls=http://0.0.0.0:$CLIENT_PORT",
            "--advertise-client-urls=http://localhost:$CLIENT_PORT",
            "--listen-peer-urls=http://0.0.0.0:$PEER_PORT",
            "--initial-advertise-peer-urls=$PEER_SCHEME://$name:$PEER_PORT",
            "--initial-cluster=$initial",
        )
        container
    }
    Startables.deepStart(containers).join()
    return EtcdCluster(network, containers)
}

private fun urlOf(container: GenericContainer<*>): String = "http://localhost:${container.getMappedPort(CLIENT_PORT)}"
