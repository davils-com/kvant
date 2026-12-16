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

package com.davils.kvant.core.internal.client

import com.davils.kontinuity.circuitbreaker.CircuitState
import com.davils.kore.core.validation.violation.ViolationCode
import com.davils.kore.kheck.Logger
import com.davils.kore.kheck.debug
import com.davils.kore.kheck.error
import com.davils.kore.kheck.info
import com.davils.kore.kheck.record.LogEventBuilder
import com.davils.kore.kheck.warn
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.failure.StatusCode

private const val CLIENT: String = "client"
private const val ENDPOINT: String = "endpoint"
private const val METHOD: String = "method"
private const val HEX: Int = 16

internal class ClientLog(private val client: String, root: Logger) {
    private val logger: Logger = clientLoggerOf(root)

    fun connected(endpoint: Endpoint, member: Long, version: String) {
        logger.info {
            named(endpoint)
            field(name = "member", value = member.toULong().toString(HEX))
            field(name = "version", value = version)
            "Connected to a member of etcd"
        }
    }

    fun refused(endpoint: Endpoint, code: ViolationCode) {
        logger.warn {
            named(endpoint)
            field(name = "code", value = code.value)
            "Refused a member of etcd"
        }
    }

    fun endpointsChanged(endpoints: List<Endpoint>) {
        logger.info {
            field(name = CLIENT, value = client)
            field(name = "endpoints", value = endpoints.size)
            "The endpoints of the client changed"
        }
    }

    fun leaderChanged(previous: Long, leader: Long) {
        logger.info {
            field(name = CLIENT, value = client)
            field(name = "previous", value = previous.toULong().toString(HEX))
            field(name = "leader", value = leader.toULong().toString(HEX))
            "The leader of etcd changed"
        }
    }

    fun electing(endpoint: Endpoint, method: String, error: ServerError) {
        logger.debug {
            named(endpoint)
            field(name = METHOD, value = method)
            field(name = "error", value = error.name)
            "A member of etcd answered while the cluster elects a leader"
        }
    }

    fun breakerChanged(endpoint: Endpoint, state: CircuitState) {
        if (state == CircuitState.Open) breakerOpened(endpoint)
        if (state == CircuitState.Closed) breakerClosed(endpoint)
    }

    fun retriesExhausted(method: String, attempts: Int, failure: EtcdFailure) {
        logger.warn {
            field(name = CLIENT, value = client)
            field(name = METHOD, value = method)
            field(name = "attempts", value = attempts)
            field(name = "failure", value = failure.description)
            "A call to etcd failed after its retries"
        }
    }

    fun outcomeUnknown(method: String, code: StatusCode) {
        logger.warn {
            field(name = CLIENT, value = client)
            field(name = METHOD, value = method)
            field(name = "code", value = code.name)
            "A write to etcd may have been applied, its outcome is unknown"
        }
    }

    fun watchStreamOpened(endpoint: Endpoint, watches: Int) {
        logger.info {
            named(endpoint)
            field(name = "watches", value = watches)
            "The watch stream was opened again"
        }
    }

    fun watchCompacted(compactRevision: Long) {
        logger.warn {
            field(name = CLIENT, value = client)
            field(name = "compactRevision", value = compactRevision)
            "etcd cancelled a watch because its revision was compacted"
        }
    }

    fun leaseLost(lease: Long) {
        logger.warn {
            field(name = CLIENT, value = client)
            field(name = "lease", value = lease.toULong().toString(HEX))
            "A lease the client kept alive expired"
        }
    }

    fun shutdown(phase: String) {
        logger.info {
            field(name = CLIENT, value = client)
            field(name = "phase", value = phase)
            "The client is shutting down"
        }
    }

    fun closed() {
        logger.info {
            field(name = CLIENT, value = client)
            "The client is closed"
        }
    }

    fun unexpected(loop: String, cause: Throwable) {
        logger.error {
            cause(cause)
            field(name = CLIENT, value = client)
            field(name = "loop", value = loop)
            "A background loop of the client failed unexpectedly"
        }
    }

    private fun breakerOpened(endpoint: Endpoint) {
        logger.warn {
            named(endpoint)
            "The breaker of a member of etcd opened"
        }
    }

    private fun breakerClosed(endpoint: Endpoint) {
        logger.info {
            named(endpoint)
            "The breaker of a member of etcd closed"
        }
    }

    private fun LogEventBuilder.named(endpoint: Endpoint) {
        field(name = CLIENT, value = client)
        field(name = ENDPOINT, value = endpoint.toString())
    }

    private companion object {
        const val KVANT: String = "kvant"
        const val CORE: String = "core"

        fun clientLoggerOf(root: Logger): Logger {
            val kvant = root.child(KVANT)
            return kvant.child(CORE).child(CLIENT)
        }
    }
}
