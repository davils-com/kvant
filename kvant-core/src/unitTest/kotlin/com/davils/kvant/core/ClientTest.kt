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

package com.davils.kvant.core

import com.davils.kollect.core.health.HealthStatus
import com.davils.kollect.core.meterRegistry
import com.davils.konfetti.core.Envelope
import com.davils.konfetti.testing.testEventBus
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.StatusCode
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.fixture.countOf
import com.davils.kvant.core.fixture.eventsOf
import com.davils.kvant.core.fixture.withEtcd
import com.davils.kvant.core.namespace.namespaced
import com.davils.kvant.core.telemetry.ClientEvent
import com.davils.kvant.testing.testEtcd
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlin.time.Duration.Companion.milliseconds

private const val INNER: String = "inner/"
private const val KEY: String = "/k"

class ClientTest : FunSpec({
    test("a client knows its endpoints, namespaces and configuration") {
        withEtcd(options = { members = 2 }, configure = { namespace("/app/") }) { etcd, client ->
            client.endpoints shouldContainExactly etcd.members.map { it.endpoint }
            client.prefix shouldBe "/app/".bytes
            val inner = client.namespaced(INNER)
            inner.prefix shouldBe "/app/inner/".bytes
            inner.namespaced("/x".bytes).prefix shouldBe "/app/inner//x".bytes
            inner.toString() shouldContain "bytes"
            client.kv.put(key = "k".bytes, value = "v".bytes)
            inner.kv.countOf("k") shouldBe 0L
            client.isClosed shouldBe false
            client.configuration.name shouldBe "etcd"
            client.toString() shouldContain "EtcdClient"
        }
    }

    test("a closed client refuses every call") {
        testEtcd().use { etcd ->
            coroutineScope {
                etcd.client(this).use { client ->
                    client.close()
                    client.isClosed shouldBe true
                    shouldThrow<EtcdException> { client.kv.countOf(KEY) }.failure shouldBe EtcdFailure.Closed
                    shouldThrow<EtcdException> {
                        client.watcher.eventsOf(
                            KEY,
                            count = 1,
                        )
                    }.failure shouldBe EtcdFailure.Closed
                    shouldThrow<EtcdException> { client.watcher.requestProgress() }.failure shouldBe EtcdFailure.Closed
                    shouldThrow<EtcdException> { client.leases.keepAliveOnce(1L) }.failure shouldBe EtcdFailure.Closed
                    client.shutdown()
                }
            }
        }
    }

    test("shutting down ends the watches of a client") {
        testEtcd().use { etcd ->
            coroutineScope {
                etcd.client(this).use { client ->
                    val watched = async(start = CoroutineStart.UNDISPATCHED) {
                        shouldThrow<EtcdException> { client.watcher.eventsOf(KEY, count = 1) }
                    }
                    delay(200.milliseconds)
                    client.shutdown()
                    watched.await().failure shouldBe EtcdFailure.Closed
                }
            }
        }
    }

    test("the health follows the leader and the alarms") {
        withEtcd { etcd, client ->
            val indicator = client.healthIndicator()
            indicator.check().status shouldBe HealthStatus.Up
            etcd.faults.raiseNoSpace()
            indicator.check().status shouldBe HealthStatus.Degraded
            etcd.faults.loseLeader()
            indicator.check().status shouldBe HealthStatus.Down
            etcd.faults.electLeader()
        }
    }

    test("telemetry counts calls and publishes events") {
        coroutineScope {
            val bus = testEventBus(this)
            val registry = meterRegistry()
            withEtcd(configure = {
                telemetry {
                    meters(registry)
                    events(bus)
                }
            }) { etcd, client ->
                val topic = bus[ClientEvent.TOPIC]
                val events = async(start = CoroutineStart.UNDISPATCHED) {
                    val published = topic.events()
                    published.take(2).toList()
                }
                while (!topic.hasConsumers) delay(10.milliseconds)
                etcd.faults.failTransport(StatusCode.UNAVAILABLE, times = 1, method = "etcdserverpb.KV/Range")
                client.kv.get("/k".bytes)
                etcd.faults.failTransport(StatusCode.UNAVAILABLE, times = 1, method = "etcdserverpb.KV/Put")
                shouldThrow<EtcdException> { client.kv.put(key = "/k".bytes, value = "v".bytes) }
                val payloads = events.await().map(Envelope<ClientEvent>::payload)
                payloads.first().toString() shouldContain "Retrying"
                payloads.last().toString() shouldContain "OutcomeUnknown"
                val names = registry.snapshot().families.map { family -> family.descriptor.name.toString() }
                names shouldContain "kvant.client.calls"
                "kvant.client.calls"
            }
            bus.close()
        }
    }
})
