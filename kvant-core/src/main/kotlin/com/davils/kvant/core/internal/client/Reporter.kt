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

import com.davils.knot.failure.FailureHandler
import com.davils.knot.failure.FailureOrigin
import com.davils.kollect.core.Family
import com.davils.kollect.core.MeterRegistry
import com.davils.kollect.core.meter.Counter
import com.davils.kollect.core.meter.Timer
import com.davils.kollect.core.trace.Tracer
import com.davils.konfetti.core.publish.Emitter
import com.davils.kore.core.failure.attempted
import com.davils.kore.kheck.Logger
import com.davils.kvant.core.telemetry.ClientEvent
import com.davils.kvant.core.telemetry.Telemetry
import kotlin.time.Duration

private const val CALLS: String = "kvant.client.calls"
private const val CALLS_TEXT: String = "The calls of etcd clients, by client, method and outcome."
private const val DURATIONS: String = "kvant.client.call.duration"
private const val DURATIONS_TEXT: String = "How long the calls of etcd clients took, their retries included."
private const val CLIENT: String = "client"
private const val METHOD: String = "method"
private const val OUTCOME: String = "outcome"
private const val ORIGIN_PREFIX: String = "etcd-"

internal class Reporter(
    val client: String,
    telemetry: Telemetry,
    logger: Logger = Logger.None,
    private val failures: FailureHandler? = null,
) {
    private val calls: Family<Counter>? = telemetry.meters?.let(::callsOf)
    private val durations: Family<Timer>? = telemetry.meters?.let(::durationsOf)
    private val emitter: Emitter<ClientEvent>? = telemetry.events?.let { bus -> Emitter(bus, ClientEvent.TOPIC) }

    val tracer: Tracer = telemetry.tracer

    val log: ClientLog = ClientLog(client, logger)

    fun called(method: String, outcome: String, duration: Duration) {
        calls?.run { with(client, method, outcome).increment() }
        durations?.run { with(client, method).record(duration) }
    }

    fun publish(event: () -> ClientEvent) {
        emitter?.emit(event)
    }

    suspend fun guarded(loop: String, failed: suspend (Throwable) -> Unit = {}, block: suspend () -> Unit) {
        attempted { block() }.onFailure { unexpected ->
            log.unexpected(loop, unexpected)
            failures?.submit(unexpected, FailureOrigin.Component(kind = ORIGIN_PREFIX + loop, name = client))
            failed(unexpected)
        }
    }

    private companion object {
        fun callsOf(registry: MeterRegistry): Family<Counter> {
            val registration = registry.counter(CALLS) {
                description = CALLS_TEXT
                labelKeys(CLIENT, METHOD, OUTCOME)
            }
            return registration.family
        }

        fun durationsOf(registry: MeterRegistry): Family<Timer> {
            val registration = registry.timer(DURATIONS) {
                description = DURATIONS_TEXT
                labelKeys(CLIENT, METHOD)
            }
            return registration.family
        }
    }
}
