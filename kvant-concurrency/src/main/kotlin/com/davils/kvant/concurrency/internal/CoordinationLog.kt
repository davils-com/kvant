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

package com.davils.kvant.concurrency.internal

import com.davils.kore.kheck.Logger
import com.davils.kore.kheck.info
import com.davils.kore.kheck.record.LogEventBuilder
import com.davils.kore.kheck.warn
import com.davils.kvant.core.namespace.Namespace
import kotlin.time.Duration

private const val KVANT: String = "kvant"
private const val CONCURRENCY: String = "concurrency"
private const val CLIENT: String = "client"
private const val LEASE: String = "lease"

internal class CoordinationLog(namespace: Namespace, component: String) {
    private val client: String = namespace.configuration.name
    private val logger: Logger = componentLoggerOf(namespace.configuration.logger, component)

    fun sessionOpened(lease: Long, ttl: Duration) {
        logger.info {
            leased(lease)
            field(name = "ttl", value = ttl.inWholeSeconds)
            "A session was opened"
        }
    }

    fun sessionEnded(lease: Long, cause: Throwable) {
        logger.warn {
            cause(cause)
            leased(lease)
            "A session ended because the keepalive of its lease failed"
        }
    }

    fun sessionClosed(lease: Long) {
        logger.info {
            leased(lease)
            "A session was closed and its lease revoked"
        }
    }

    fun elected(lease: Long, revision: Long) {
        logger.info {
            leased(lease)
            field(name = "revision", value = revision)
            "A candidate became the leader of an election"
        }
    }

    fun resigned(lease: Long) {
        logger.info {
            leased(lease)
            "The leader of an election resigned"
        }
    }

    private fun LogEventBuilder.leased(lease: Long) {
        field(name = CLIENT, value = client)
        field(name = LEASE, value = leaseName(lease))
    }

    private companion object {
        fun componentLoggerOf(root: Logger, component: String): Logger {
            val kvant = root.child(KVANT)
            return kvant.child(CONCURRENCY).child(component)
        }
    }
}
