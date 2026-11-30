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
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.fixture.Tally
import com.davils.kvant.core.fixture.VERSIONS
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.fixture.etcdCluster
import com.davils.kvant.core.fixture.increment
import com.davils.kvant.core.fixture.leaderOf
import com.davils.kvant.core.fixture.memberIdOf
import com.davils.kvant.core.fixture.pausedFor
import com.davils.kvant.core.fixture.text
import com.davils.kvant.core.fixture.valueOf
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private const val MEMBERS: Int = 3
private const val WORKERS: Int = 4
private const val INCREMENTS: Int = 25
private const val WRITES: Int = 60
private const val COUNTER_KEY: String = "/chaos/counter"
private val COUNTER = COUNTER_KEY.bytes
private const val END: String = "/chaos/w/end"
private val PAUSE = 4.seconds

class ClusterIntegrationTest : FunSpec({
    withData(nameFn = { version -> "a cluster of etcd $version" }, VERSIONS) { version ->
        etcdCluster(version, size = MEMBERS).use { cluster ->
            test("lists its members and reports one leader on every member") {
                coroutineScope {
                    cluster.client(this).use { client ->
                        client.cluster.members() shouldHaveSize MEMBERS
                        val leaders = cluster.endpoints.map { endpoint -> client.maintenance.status(endpoint).leader }
                        leaders.toSet() shouldHaveSize 1
                    }
                }
            }

            test("loses no increment of a compare-and-set counter while its leader pauses") {
                coroutineScope {
                    cluster.client(this) { timeouts { call = 5.seconds } }.use { client ->
                        client.kv.put(key = COUNTER, value = "0".bytes)
                        val leader = cluster.leaderOf(client)
                        val tallies = List(WORKERS) { Tally() }
                        withTimeout(3.minutes) {
                            coroutineScope {
                                tallies.forEach { tally -> launch { client.incremented(tally) } }
                                delay(500.milliseconds)
                                leader.pausedFor(PAUSE)
                            }
                        }
                        val confirmed = tallies.sumOf(Tally::confirmed)
                        val unknown = tallies.sumOf(Tally::unknown)
                        val counted = client.valueOf(COUNTER_KEY)?.toInt()
                        confirmed + unknown shouldBe WORKERS * INCREMENTS
                        checkNotNull(counted) shouldBeInRange confirmed..confirmed + unknown
                    }
                }
            }

            test("delivers every write once and in order to a watch while its leader pauses") {
                coroutineScope {
                    cluster.client(this) { timeouts { call = 5.seconds } }.use { client ->
                        val started = client.kv.put(key = "/chaos/start".bytes, value = "0".bytes)
                        val start = started.header.revision + 1
                        val watched = async(start = CoroutineStart.UNDISPATCHED) {
                            val responses = client.watcher.watch("/chaos/w/".bytes) {
                                prefix()
                                startRevision = start
                            }
                            val events = responses.transform { response ->
                                response.events.forEach { event ->
                                    emit(
                                        event,
                                    )
                                }
                            }
                            events.takeWhile { event -> event.kv.key.text != END }.toList()
                        }
                        val written = mutableListOf<String>()
                        val pause = launch {
                            delay(1.seconds)
                            cluster.leaderOf(client).pausedFor(PAUSE)
                        }
                        repeat(WRITES) { index ->
                            val key = "/chaos/w/$index"
                            if (writtenOnce(client, key)) written += key
                        }
                        pause.join()
                        writtenOnce(client, END)
                        val events = withTimeout(1.minutes) { watched.await() }
                        val revisions = events.map { event -> event.kv.modRevision }
                        revisions shouldBe revisions.sorted().distinct()
                        events.map { event -> event.kv.key.text } shouldContainAll written
                    }
                }
            }

            test("moves its leadership on request") {
                coroutineScope {
                    cluster.client(this).use { client ->
                        val leader = cluster.leaderOf(client)
                        val target = cluster.nodes.first { node -> node != leader }
                        val targetId = client.memberIdOf(target)
                        client.maintenance.moveLeader(targetId)
                        client.maintenance.status().leader shouldBe targetId
                    }
                }
            }
        }
    }
})

private suspend fun writtenOnce(client: EtcdClient, key: String): Boolean {
    var isConfirmed: Boolean? = null
    while (isConfirmed == null) isConfirmed = attemptedWrite(client, key)
    return isConfirmed
}

private suspend fun attemptedWrite(client: EtcdClient, key: String): Boolean? = try {
    client.kv.put(key = key.bytes, value = key.bytes)
    true
} catch (expectedFailure: EtcdException) {
    false.takeIf { expectedFailure.failure is EtcdFailure.OutcomeUnknown }
}

private suspend fun EtcdClient.incremented(tally: Tally) {
    repeat(INCREMENTS) { increment(COUNTER, tally) }
}
