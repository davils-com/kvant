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

package com.davils.kvant.core.internal.discovery

import com.davils.knot.failure.FailureOrigin
import com.davils.knot.failure.UnexpectedFailure
import com.davils.kvant.core.EtcdClient
import com.davils.kvant.core.config.ClientConfigurationBuilder
import com.davils.kvant.core.endpoint.Discovery
import com.davils.kvant.core.endpoint.DiscoveryBuilder
import com.davils.kvant.core.endpoint.DnsSrv
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.fixture.DEFECT
import com.davils.kvant.core.fixture.recordOf
import com.davils.kvant.core.fixture.recordingFailures
import com.davils.kvant.core.fixture.textOf
import com.davils.kvant.core.internal.client.Reporter
import com.davils.kvant.core.internal.discovery.fixture.ListedCluster
import com.davils.kvant.core.internal.discovery.fixture.UnreachableCluster
import com.davils.kvant.core.internal.discovery.fixture.idlePool
import com.davils.kvant.core.telemetry.Telemetry
import com.davils.kvant.testing.RecordingLogger
import com.davils.kvant.testing.testEtcd
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val DOMAIN: String = "example.com"
private const val ANSWER: String = "0 0 2379 etcd-0.example.com."
private const val WAIT_STEPS: Int = 50
private const val PLAINTEXT: String = "http"

private fun discoveryOf(block: DiscoveryBuilder.() -> Unit): Discovery {
    val builder = ClientConfigurationBuilder()
    builder.insecureTransport()
    builder.discovery(block)
    return builder.build().discovery
}

private fun lookupOf(): DnsSrv = discoveryOf { dnsSrv(DOMAIN) { refreshInterval = 1.seconds } }.dnsSrv ?: error(DOMAIN)

private fun discovererOf(discovery: Discovery, answers: List<String>?): Discoverer = Discoverer(
    discovery = discovery,
    pool = idlePool(),
    cluster = UnreachableCluster,
    reporter = Reporter("test", Telemetry.None),
    lookup = { answers },
)

private suspend fun awaitEndpoints(client: EtcdClient, count: Int) {
    var waited = 0
    while (client.endpoints.size < count && waited < WAIT_STEPS) {
        delay(100.milliseconds)
        waited += 1
    }
}

class DiscovererTest : FunSpec({
    context("an SRV record") {
        test("is parsed strictly") {
            val record = parseSrv("10 60 2379 etcd-0.example.com.")
            record?.priority shouldBe 10
            record?.weight shouldBe 60
            record?.port shouldBe 2379
            record?.target shouldBe "etcd-0.example.com"
            parseSrv("10 60 2379").shouldBeNull()
            parseSrv("10 60 99999 etcd.").shouldBeNull()
            parseSrv("x 60 2379 etcd.").shouldBeNull()
            parseSrv("10 60 2379 -bad-.").shouldBeNull()
            parseSrv("1 1 1 " + "a".repeat(600)).shouldBeNull()
        }

        test("answers become endpoints ordered by priority and weight") {
            val answers = listOf("20 1 2379 b.example.com.", "10 5 2379 a.example.com.", "10 9 2380 c.example.com.")
            val found = endpointsOf(lookupOf(), answers).orEmpty()
            val endpoints = found.map(Endpoint::toString)
            endpoints shouldContainExactly listOf(
                "https://c.example.com:2380",
                "https://a.example.com:2379",
                "https://b.example.com:2379",
            )
            endpointsOf(lookupOf(), listOf("10 5 0 a.example.com.")).shouldBeNull()
            endpointsOf(lookupOf(), listOf("garbage")).shouldBeNull()
            endpointsOf(lookupOf(), List(65) { index -> "1 1 2379 m$index.example.com." }).shouldBeNull()
            val plain = discoveryOf { dnsSrv(DOMAIN) { isSecure = false } }.dnsSrv ?: error(DOMAIN)
            val plainFound = endpointsOf(plain, listOf(ANSWER)).orEmpty()
            plainFound.single().isSecure shouldBe false
        }
    }

    context("the trust in hosts") {
        test("refuses SRV targets outside of the domain of the lookup") {
            endpointsOf(lookupOf(), listOf("0 0 2379 evil.example.org.")).shouldBeNull()
            endpointsOf(lookupOf(), listOf("0 0 2379 example.com.")).orEmpty().size shouldBe 1
        }

        test("admits the seeds, their domain and the IP addresses of an IP cluster") {
            val named = HostTrust(
                discoveryOf { static("https://etcd-0.prod.example.com:2379", "https://localhost:2379") },
            )
            named.allows("etcd-0.prod.example.com") shouldBe true
            named.allows("etcd-3.prod.example.com") shouldBe true
            named.allows("localhost") shouldBe true
            named.allows("evil.example.org") shouldBe false
            named.allows("10.0.0.1") shouldBe false
            val addressed = HostTrust(discoveryOf { static("https://10.0.0.1:2379") })
            addressed.allows("10.0.0.2") shouldBe true
            addressed.allows("etcd.example.com") shouldBe false
            HostTrust(discoveryOf { dnsSrv(DOMAIN) }).allows("etcd-9.example.com") shouldBe true
        }

        test("keeps the seeds and drops foreign members when the members are listed") {
            val seed = "https://etcd-0.prod.example.com:2379"
            val pool = idlePool()
            val discoverer = Discoverer(
                discovery = discoveryOf { static(seed) },
                pool = pool,
                cluster = ListedCluster(
                    listOf(
                        "https://evil.example.org:2379",
                        "$PLAINTEXT://etcd-2.prod.example.com:2379",
                        "https://etcd-1.prod.example.com:2379",
                    ),
                ),
                reporter = Reporter("test", Telemetry.None),
                lookup = { null },
            )
            discoverer.refreshFromMembers() shouldBe true
            pool.endpoints.map { endpoint -> endpoint.toString() } shouldContainExactly listOf(
                seed,
                "https://etcd-1.prod.example.com:2379",
            )
        }
    }

    test("a lookup of a name that does not exist finds nothing") {
        val executor = Executors.newSingleThreadExecutor()
        executor.asCoroutineDispatcher().use { dispatcher ->
            val answers = SrvLookup.jndi(dispatcher).answers("_etcd-client-ssl._tcp.kvant.invalid")
            answers.orEmpty() shouldBe emptyList()
        }
    }

    context("a discoverer") {
        test("takes the endpoints of DNS and ignores answers that fail or do not change") {
            val discoverer = discovererOf(discoveryOf { dnsSrv(DOMAIN) }, listOf(ANSWER))
            discoverer.refreshFromDns(lookupOf()) shouldBe true
            discoverer.refreshFromDns(lookupOf()) shouldBe false
            discovererOf(discoveryOf { dnsSrv(DOMAIN) }, null).refreshFromDns(lookupOf()) shouldBe false
            discovererOf(discoveryOf { dnsSrv(DOMAIN) }, listOf("garbage")).refreshFromDns(lookupOf()) shouldBe false
        }

        test("keeps its endpoints when the members cannot be listed") {
            discovererOf(discoveryOf { static("https://etcd:2379") }, null).refreshFromMembers() shouldBe false
        }

        test("looks up once without a refresh interval") {
            val discoverer = discovererOf(discoveryOf { dnsSrv(DOMAIN) }, listOf(ANSWER))
            coroutineScope { discoverer.start(this) }
            discoverer.refreshFromDns(lookupOf()) shouldBe false
        }

        test("looks up and synchronises in the background") {
            coroutineScope {
                val discoverer = discovererOf(
                    discoveryOf {
                        dnsSrv(DOMAIN) { refreshInterval = 1.seconds }
                        memberSync { interval = 1.seconds }
                    },
                    listOf(ANSWER),
                )
                val job = launch { discoverer.start(this) }
                delay(1500.milliseconds)
                job.cancel()
            }
        }
    }

    test("a client keeps its endpoints in step with the members") {
        testEtcd { members = 3 }.use { etcd ->
            coroutineScope {
                etcd.client(this, reached = etcd.members.take(1), syncInterval = 1.seconds).use { client ->
                    client.endpoints.size shouldBe 1
                    awaitEndpoints(client, count = 3)
                    client.endpoints shouldContainExactly etcd.members.map { it.endpoint }
                }
            }
        }
    }

    test("a defect of a lookup goes to the failure handler and the log and ends the discovery") {
        val logger = RecordingLogger()
        val seen = CompletableDeferred<UnexpectedFailure>()
        coroutineScope {
            recordingFailures(seen).use { handler ->
                val discoverer = Discoverer(
                    discovery = discoveryOf { dnsSrv(DOMAIN) },
                    pool = idlePool(),
                    cluster = UnreachableCluster,
                    reporter = Reporter(
                        client = "test",
                        telemetry = Telemetry.None,
                        logger = logger,
                        failures = handler,
                    ),
                    lookup = { error(DEFECT) },
                )
                val job = launch { discoverer.start(this) }
                seen.await().origin shouldBe FailureOrigin.Component(kind = "etcd-discovery", name = "test")
                job.join()
                logger.recordOf("A background loop of the client failed unexpectedly").textOf("loop") shouldBe
                    "discovery"
            }
        }
    }
})
