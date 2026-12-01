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

import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.fixture.VERSIONS
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.fixture.etcdCluster
import com.davils.kvant.core.fixture.text
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

private const val MEMBERS: Int = 3
private const val READS: Int = 5
private const val KEY: String = "/hanging/key"
private const val ATTEMPTS_THROUGH_ELECTION: Int = 8

private val perAttempt: Duration = 1500.milliseconds
private val probe: Duration = 1.seconds
private val pause: Duration = 5.seconds
private val ttlBeyondPausedLeader: Duration = 30.seconds
private val quickRead: Duration = 8.seconds
private val settle: Duration = 1.seconds

class HangingIntegrationTest : FunSpec({
    withData(nameFn = { version -> "a cluster of etcd $version" }, VERSIONS) { version ->
        test("keeps serving reads, renewals and watches while each of its members hangs in turn") {
            etcdCluster(version, size = MEMBERS).use { cluster ->
                coroutineScope {
                    val client = cluster.client(this) {
                        timeouts {
                            attempt = perAttempt
                            streamProbe = probe
                        }
                        resilience { retry { maxAttempts = ATTEMPTS_THROUGH_ELECTION } }
                    }
                    client.use { watching ->
                        watching.kv.put(key = KEY.bytes, value = "start".bytes)
                        val lease = watching.leases.grant(ttlBeyondPausedLeader)
                        val renewals = watching.leases.keepAlive(lease.id)
                        val renewing = launch { renewals.collect { } }
                        val watch = watching.watcher.watch(KEY.bytes)
                        val seen = async { watch.take(MEMBERS).toList() }
                        delay(settle)
                        cluster.nodes.forEachIndexed { index, node ->
                            node.pause()
                            try {
                                repeat(READS) {
                                    val started = TimeSource.Monotonic.markNow()
                                    watching.kv.get(KEY.bytes)
                                    (started.elapsedNow() < quickRead) shouldBe true
                                }
                                val writer = cluster.client(this) {
                                    timeouts { attempt = perAttempt }
                                    resilience { retry { maxAttempts = ATTEMPTS_THROUGH_ELECTION } }
                                }
                                written(writer, "value-$index")
                                delay(pause)
                            } finally {
                                node.unpause()
                            }
                            delay(settle)
                        }
                        val events = seen.await().flatMap { response -> response.events }
                        val values = events.map { event -> event.kv.value.text }
                        values shouldBe List(MEMBERS) { index -> "value-$index" }
                        watching.leases.timeToLive(lease.id).isExpired shouldBe false
                        renewing.cancel()
                    }
                }
            }
        }
    }
})

private suspend fun written(writer: EtcdClient, value: String) {
    writer.use { client ->
        var isWritten = false
        while (!isWritten) {
            isWritten = try {
                client.kv.put(key = KEY.bytes, value = value.bytes)
                true
            } catch (expectedFailure: EtcdException) {
                val stored = client.kv.get(KEY.bytes)
                val entry = stored.kvs.single()
                entry.value.text == value
            }
        }
    }
}
