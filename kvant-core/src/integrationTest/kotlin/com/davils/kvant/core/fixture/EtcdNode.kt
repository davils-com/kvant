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

import com.davils.kvant.core.endpoint.Endpoint
import org.testcontainers.DockerClientFactory
import org.testcontainers.containers.GenericContainer

const val CLIENT_PORT: Int = 2379

class EtcdNode(val name: String, val container: GenericContainer<*>, private val scheme: String) {
    val endpoint: Endpoint get() = Endpoint.parse("$scheme://localhost:${container.getMappedPort(CLIENT_PORT)}")

    fun pause() {
        val command = docker().pauseContainerCmd(container.containerId)
        command.exec()
    }

    fun unpause() {
        val command = docker().unpauseContainerCmd(container.containerId)
        command.exec()
    }

    private fun docker() = DockerClientFactory.instance().client()

    override fun toString(): String = "EtcdNode($name)"
}
