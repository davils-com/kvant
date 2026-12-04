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

@file:OptIn(DavilsInternal::class)

package com.davils.kvant.testing

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.failure.StatusCode
import com.davils.kvant.core.maintenance.AlarmType
import com.davils.kvant.core.protocol.schema.KvService
import com.davils.kvant.core.protocol.schema.LeaseService
import com.davils.kvant.core.protocol.schema.WatchService
import com.davils.kvant.testing.fixture.bytes
import com.davils.kvant.testing.fixture.countOf
import com.davils.kvant.testing.fixture.failureOf
import com.davils.kvant.testing.fixture.refusedWith
import com.davils.kvant.testing.fixture.text
import com.davils.kvant.testing.fixture.valueOf
import com.davils.kvant.testing.fixture.withEtcd
import com.davils.kvant.testing.fixture.write
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.comparables.shouldBeGreaterThanOrEqualTo
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

private const val KEY: String = "/fault"
private val RANGE: String = KvService.RANGE.fullName
private val PUT: String = KvService.PUT.fullName
private val WATCH: String = WatchService.WATCH.fullName
private val KEEP_ALIVE: String = LeaseService.LEASE_KEEP_ALIVE.fullName
private val SETTLE = 300.milliseconds
private val LAG = 400.milliseconds
private val QUIET = 500.milliseconds
private val LEASE_TTL = 30.seconds

class FaultsTest : FunSpec({
    context("a planned failure") {
        test("fails the next calls of its method as often as planned and is then spent") {
            withEtcd(configure = { resilience { retry { maxAttempts = 1 } } }) { etcd, client ->
                etcd.faults.fail(ServerError.NO_SPACE, times = 2, method = PUT)
                repeat(2) { refusedWith(ServerError.NO_SPACE) { client.write(KEY to "1") } }
                client.write(KEY to "1")
                client.valueOf(KEY) shouldBe "1"
            }
        }

        test("without a method fails whatever call comes next") {
            withEtcd(configure = { resilience { retry { maxAttempts = 1 } } }) { etcd, client ->
                client.countOf(KEY)
                etcd.faults.fail(ServerError.CORRUPT)
                refusedWith(ServerError.CORRUPT) { client.countOf(KEY) }
            }
        }

        test("of the transport carries its code") {
            withEtcd(configure = { resilience { retry { maxAttempts = 1 } } }) { etcd, client ->
                etcd.faults.failTransport(StatusCode.RESOURCE_EXHAUSTED, method = RANGE)
                failureOf { client.countOf(KEY) } shouldBe EtcdFailure.Transport(StatusCode.RESOURCE_EXHAUSTED)
            }
        }

        test("is dropped when the faults are cleared") {
            withEtcd { etcd, client ->
                etcd.faults.fail(ServerError.NO_SPACE, method = PUT)
                etcd.faults.fragmentWatches(1)
                etcd.faults.replayEarlier()
                etcd.faults.clear()
                client.write(KEY to "1")
                client.valueOf(KEY) shouldBe "1"
            }
        }
    }

    context("an answer") {
        test("that is corrupt cannot be read") {
            withEtcd { etcd, client ->
                etcd.faults.corrupt(RANGE)
                failureOf { client.countOf(KEY) } shouldBe EtcdFailure.Malformed
            }
        }

        test("that hangs runs into the deadline") {
            withEtcd(configure = { timeouts { call = SETTLE } }) { etcd, client ->
                etcd.faults.hang(RANGE)
                failureOf { client.countOf(KEY) } shouldBe EtcdFailure.DeadlineExceeded
            }
        }
    }

    context("the leader") {
        test("that is lost refuses calls that need one until one is elected") {
            withEtcd(configure = { resilience { retry { maxAttempts = 1 } } }) { etcd, client ->
                etcd.faults.loseLeader()
                refusedWith(ServerError.NO_LEADER) { client.countOf(KEY) }
                etcd.faults.electLeader()
                client.countOf(KEY) shouldBe 0L
                client.maintenance.status().leader shouldBe etcd.members.first().id
            }
        }
    }

    context("an alarm") {
        test("of exhausted space is raised and disarmed") {
            withEtcd { etcd, client ->
                etcd.faults.raiseNoSpace()
                val alarms = client.maintenance.alarms()
                alarms.map { alarm -> alarm.type } shouldContainExactly listOf(AlarmType.NOSPACE)
                client.maintenance.disarm(alarms.single()) shouldContainExactly alarms
                client.maintenance.alarms().shouldBeEmpty()
            }
        }
    }

    context("a broken stream") {
        test("of watches is resumed by the client") {
            withEtcd { etcd, client ->
                val watched = async(start = CoroutineStart.UNDISPATCHED) {
                    val responses = client.watcher.watch(KEY.bytes)
                    responses.take(2).toList()
                }
                delay(SETTLE)
                client.write(KEY to "1")
                delay(SETTLE)
                etcd.faults.breakStreams()
                delay(1.seconds)
                client.write(KEY to "2")
                val events = watched.await().map { response -> response.events.single() }
                val values = events.map { event -> event.kv.value.text }
                values shouldContainExactly listOf("1", "2")
            }
        }

        test("of keepalives is reopened by the client") {
            withEtcd { etcd, client ->
                val lease = client.leases.grant(3.seconds)
                val renewals = async(start = CoroutineStart.UNDISPATCHED) {
                    val kept = client.leases.keepAlive(lease.id)
                    kept.take(2).toList()
                }
                delay(SETTLE)
                etcd.faults.breakStreams()
                renewals.await() shouldContainExactly listOf(3.seconds, 3.seconds)
            }
        }
    }

    context("a stream that is refused for good") {
        test("fails its watches") {
            withEtcd { etcd, client ->
                etcd.faults.fail(ServerError.PERMISSION_DENIED, method = WATCH)
                val watch = client.watcher.watch(KEY.bytes)
                (failureOf { watch.first() } as EtcdFailure.Server).error shouldBe ServerError.PERMISSION_DENIED
            }
        }

        test("fails its keepalives") {
            withEtcd { etcd, client ->
                val lease = client.leases.grant(3.seconds)
                etcd.faults.fail(ServerError.PERMISSION_DENIED, method = KEEP_ALIVE)
                val kept = client.leases.keepAlive(lease.id)
                (failureOf { kept.first() } as EtcdFailure.Server).error shouldBe ServerError.PERMISSION_DENIED
            }
        }
    }

    context("a watch") {
        test("gets its events in fragments and once each") {
            withEtcd { etcd, client ->
                val first = client.write(KEY to "1")
                client.write(KEY to "2")
                etcd.faults.fragmentWatches(1)
                etcd.faults.replayEarlier()
                val responses = client.watcher.watch(KEY.bytes) { startRevision = first + 1 }
                val response = responses.first()
                val events = response.events
                events.map { event -> event.kv.value.text } shouldContainExactly listOf("2")
            }
        }
    }

    context("a compaction") {
        test("fails reads and watches before it and keeps the revision it names") {
            withEtcd { etcd, client ->
                val first = client.write(KEY to "1")
                val second = client.write(KEY to "2")
                etcd.faults.compact(second)
                val watched = failureOf { client.watcher.watch(KEY.bytes) { startRevision = first }.first() }
                watched shouldBe EtcdFailure.Compacted(second)
                val kept = client.watcher.watch(KEY.bytes) { startRevision = second }
                val events = kept.first().events
                events.map { event -> event.kv.value.text } shouldContainExactly listOf("2")
            }
        }

        test("refuses a revision that is not positive or lies past the current one") {
            withEtcd { etcd, _ ->
                shouldThrow<IllegalArgumentException> { etcd.faults.compact(0L) }
                shouldThrow<IllegalArgumentException> { etcd.faults.compact(etcd.revision + 1) }
                etcd.faults.compact(etcd.revision)
            }
        }
    }

    context("a delayed watch") {
        test("gets every message after the delay and in order") {
            withEtcd { etcd, client ->
                val start = client.write(KEY to "1")
                client.write(KEY to "2")
                etcd.faults.delayWatch(LAG)
                val began = TimeSource.Monotonic.markNow()
                val responses = client.watcher.watch(KEY.bytes) { startRevision = start }
                val events = responses.first().events
                began.elapsedNow() shouldBeGreaterThanOrEqualTo LAG
                events.map { event -> event.kv.value.text } shouldContainExactly listOf("1", "2")
            }
        }

        test("keeps the order of messages queued before the delay ends") {
            withEtcd { etcd, client ->
                val start = client.write(KEY to "1")
                etcd.faults.delayWatch(LAG)
                val watched = async(start = CoroutineStart.UNDISPATCHED) {
                    val responses = client.watcher.watch(KEY.bytes) { startRevision = start }
                    responses.take(2).toList()
                }
                delay(SETTLE)
                etcd.faults.delayWatch(Duration.ZERO)
                client.write(KEY to "2")
                val events = watched.await().map { response -> response.events.single() }
                events.map { event -> event.kv.value.text } shouldContainExactly listOf("1", "2")
            }
        }

        test("drops the messages it still delays when its stream breaks, and the client resumes the watch") {
            withEtcd { etcd, client ->
                val start = client.write(KEY to "1")
                etcd.faults.delayWatch(LAG)
                val watched = async(start = CoroutineStart.UNDISPATCHED) {
                    val responses = client.watcher.watch(KEY.bytes) { startRevision = start }
                    responses.first()
                }
                delay(SETTLE)
                etcd.faults.breakStreams()
                val events = watched.await().events
                events.map { event -> event.kv.value.text } shouldContainExactly listOf("1")
            }
        }

        test("refuses a negative delay") {
            withEtcd { etcd, _ ->
                shouldThrow<IllegalArgumentException> { etcd.faults.delayWatch((-1).milliseconds) }
            }
        }
    }

    context("a member") {
        test("that is down refuses calls until it is up again") {
            withEtcd(options = { members = 2 }, configure = { timeouts { call = 1.seconds } }) { etcd, client ->
                val member = etcd.members.first()
                member.down()
                member.isDown shouldBe true
                member.toString() shouldContain "isDown=true"
                failureOf { client.maintenance.status(member.endpoint) }.shouldBeInstanceOf<EtcdFailure>()
                client.countOf(KEY) shouldBe 0L
                member.up()
                val status = client.maintenance.status(member.endpoint)
                status.header.memberId shouldBe member.id
            }
        }

        test("that is frozen keeps its streams open but answers nothing until it is thawed") {
            withEtcd(options = { members = 2 }) { etcd, client ->
                val (member, other) = etcd.members
                val only = etcd.client(this, reached = listOf(member)) {
                    timeouts { call = 1.seconds }
                    resilience { retry { maxAttempts = 1 } }
                }
                val writer = etcd.client(this, reached = listOf(other))
                val start = writer.write(KEY to "1")
                val lease = client.leases.grant(LEASE_TTL)
                val watched = only.watcher.watch(KEY.bytes) { startRevision = start }
                val values = async { watched.take(2).toList() }
                delay(SETTLE)
                member.freeze()
                writer.write(KEY to "2")
                failureOf { only.valueOf(KEY) } shouldBe EtcdFailure.DeadlineExceeded
                withTimeoutOrNull(QUIET) { only.leases.keepAlive(lease.id).first() } shouldBe null
                withTimeoutOrNull(QUIET) { only.watcher.watch("$KEY/other".bytes).first() } shouldBe null
                values.isCompleted shouldBe false
                member.thaw()
                values.cancel()
                only.close()
                writer.close()
                val thawed = etcd.client(this, reached = listOf(member))
                thawed.use { reached -> reached.valueOf(KEY) shouldBe "2" }
            }
        }
    }
})
