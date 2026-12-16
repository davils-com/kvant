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

package com.davils.kvant.sync

import com.davils.kore.core.validation.report.ValidationException
import com.davils.kore.kheck.LogLevel
import com.davils.kore.kheck.LoggerName
import com.davils.kore.kheck.record.LogValue
import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.EtcdClient
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.sync.fixture.bytes
import com.davils.kvant.sync.fixture.text
import com.davils.kvant.sync.fixture.withClients
import com.davils.kvant.sync.fixture.withEtcd
import com.davils.kvant.sync.fixture.write
import com.davils.kvant.testing.RecordingLogger
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.comparables.shouldBeGreaterThanOrEqualTo
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlin.time.Duration.Companion.milliseconds

private const val SYNCED: String = "synced"
private const val PROGRESS: String = "progress"
private const val LOADED_M_A: String = "loaded /m/a"
private const val LOADED_M_B: String = "loaded /m/b"
private const val LOADED_M_C: String = "loaded /m/c"
private const val HISTORY_PUT_M_A: String = "history PUT /m/a"
private const val HISTORY_PUT_M_B: String = "history PUT /m/b"
private const val PUT_M_C: String = "PUT /m/c"
private const val PREFIX: String = "/m/"
private const val OTHER: String = "/other"
private const val WATCH: String = "etcdserverpb.Watch/Watch"
private const val FIRST: String = "${PREFIX}a"
private const val SECOND: String = "${PREFIX}b"
private const val THIRD: String = "${PREFIX}c"
private val SETTLE = 100.milliseconds
private val LAG = 300.milliseconds

private fun shown(event: MirrorEvent): String = when (event) {
    is MirrorEvent.Loaded -> "loaded ${event.kv.key.text}"
    is MirrorEvent.Synced -> SYNCED
    is MirrorEvent.Changed -> "${event.event.type} ${event.event.kv.key.text}"
    is MirrorEvent.History -> "history ${event.event.type} ${event.event.kv.key.text}"
    is MirrorEvent.Progress -> PROGRESS
}

private suspend fun EtcdClient.writeKeys(vararg names: String) {
    names.forEach { name -> write("$PREFIX$name" to name) }
}

private fun repeatedly(): Flow<Unit> = flow {
    while (true) {
        emit(Unit)
        delay(SETTLE)
    }
}

private suspend fun Flow<MirrorEvent>.shownUntil(
    isLast: (MirrorEvent) -> Boolean,
    onSynced: suspend () -> Unit = {},
): List<String> {
    val shownEvents = mutableListOf<String>()
    first { event ->
        shownEvents += shown(event)
        if (event is MirrorEvent.Synced) onSynced()
        isLast(event)
    }
    return shownEvents
}

class MirrorTest : FunSpec({
    test("a mirror loads the snapshot in pages, then follows every change") {
        withClients(count = 1) { [client] ->
            client.writeKeys("a", "b", "c", "d", "e")
            client.write(OTHER to "x")
            val mirrored = async(start = CoroutineStart.UNDISPATCHED) {
                val events = client.mirror(PREFIX.bytes) { pageSize = 2 }
                val taken = events.take(8).toList()
                taken.map(::shown)
            }
            delay(300.milliseconds)
            client.write("${PREFIX}f" to "f")
            client.kv.delete(FIRST.bytes)
            mirrored.await() shouldContainExactly listOf(
                LOADED_M_A,
                LOADED_M_B,
                LOADED_M_C,
                "loaded /m/d",
                "loaded /m/e",
                SYNCED,
                "PUT /m/f",
                "DELETE /m/a",
            )
        }
    }

    test("a mirror at a revision replays the changes since then with their previous values") {
        withClients(count = 1) { [client] ->
            val first = client.write(FIRST to "1")
            client.write(FIRST to "2")
            val events = client.mirror(PREFIX.bytes) {
                revision = first
                isPreviousReturned = true
            }
            val taken = events.take(3).toList()
            taken[1] shouldBe MirrorEvent.Synced(first)
            val change = taken[2] as MirrorEvent.Changed
            val previous = change.event.previous
            previous?.run { value.text } shouldBe "1"
        }
    }

    test("a mirror of a compacted revision fails") {
        withClients(count = 1) { [client] ->
            val first = client.write(FIRST to "1")
            val second = client.write(FIRST to "2")
            client.kv.compact(second)
            shouldThrow<EtcdException> { client.mirror(PREFIX.bytes) { revision = first }.toList() }
        }
    }

    test("a mirror refuses an empty prefix and settings out of bounds") {
        withClients(count = 1) { [client] ->
            shouldThrow<IllegalArgumentException> { client.mirror("".bytes) }
            val failure = shouldThrow<ValidationException> {
                client.mirror(PREFIX.bytes) {
                    pageSize = 0
                    revision = -1L
                }
            }
            failure.report.violations.size shouldBe 2
            val defaults = MirrorBuilder().build()
            defaults.toString() shouldContain "pageSize="
            shouldThrow<ValidationException> { client.mirror(PREFIX.bytes) { pageSize = Int.MAX_VALUE } }
        }
    }

    test("the events of a mirror compare by their content") {
        withClients(count = 1) { [client] ->
            client.write(FIRST to "1")
            val mirrored = client.mirror(PREFIX.bytes)
            val first = mirrored.take(1).toList()
            val loaded = first.single() as MirrorEvent.Loaded
            loaded shouldBe MirrorEvent.Loaded(loaded.kv)
            loaded.hashCode() shouldBe loaded.kv.hashCode()
            loaded shouldNotBe MirrorEvent.Synced(1L)
            loaded.toString() shouldContain "Loaded("
            MirrorEvent.Synced(1L).hashCode() shouldBe 1L.hashCode()
            MirrorEvent.Synced(1L).toString() shouldBe "Synced(revision=1)"
            MirrorEvent.Synced(1L) shouldNotBe MirrorEvent.Synced(2L)
            MirrorEvent.Synced(1L).equals("text") shouldBe false
            val revision = client.write("${PREFIX}b" to "2")
            val events = client.mirror(PREFIX.bytes) { this.revision = revision - 1 }
            val taken = events.take(3).toList()
            val changed = taken.last() as MirrorEvent.Changed
            changed shouldBe MirrorEvent.Changed(changed.event)
            changed.hashCode() shouldBe changed.event.hashCode()
            changed shouldNotBe loaded
            changed.toString() shouldContain "Changed("
        }
    }

    context("a mirror bounded by maxKeys") {
        test("loads a snapshot of exactly the bound") {
            withClients(count = 1) { [client] ->
                client.writeKeys("a", "b", "c")
                val events = client.mirror(PREFIX.bytes) {
                    maxKeys = 3
                    pageSize = 2
                }
                val taken = events.take(4).toList()
                taken.map(::shown) shouldContainExactly listOf(LOADED_M_A, LOADED_M_B, LOADED_M_C, SYNCED)
            }
        }

        test("fails one key past the bound before it emits that key") {
            withClients(count = 1) { [client] ->
                client.writeKeys("a", "b", "c", "d")
                val seen = mutableListOf<MirrorEvent>()
                val failure = shouldThrow<EtcdException> {
                    client.mirror(PREFIX.bytes) { maxKeys = 3 }.collect { event -> seen += event }
                }
                failure.failure shouldBe EtcdFailure.Refused(ClientViolationCodes.TOO_MANY_KEYS)
                seen.map(::shown) shouldContainExactly listOf(LOADED_M_A, LOADED_M_B, LOADED_M_C)
            }
        }

        test("refuses a bound outside 1 to MAX_KEYS") {
            withClients(count = 1) { [client] ->
                shouldThrow<ValidationException> { client.mirror(PREFIX.bytes) { maxKeys = 0 } }
                val past = MirrorBuilder.MAX_KEYS + 1
                shouldThrow<ValidationException> { client.mirror(PREFIX.bytes) { maxKeys = past } }
                val widest = MirrorBuilder()
                widest.maxKeys = MirrorBuilder.MAX_KEYS
                widest.build().maxKeys shouldBe MirrorBuilder.MAX_KEYS
                MirrorBuilder().build().maxKeys shouldBe MirrorBuilder.DEFAULT_MAX_KEYS
            }
        }
    }

    context("a mirror with a warm history") {
        test("replays the changes after its start before it is synced, then follows every change") {
            withClients(count = 1) { [client] ->
                val from = client.write(FIRST to "1")
                client.write(FIRST to "2")
                client.write(SECOND to "1")
                client.kv.delete(FIRST.bytes)
                client.write(OTHER to "x")
                val events = client.mirror(PREFIX.bytes) { historyFrom = from }
                val shownEvents = events.shownUntil(
                    isLast = { event -> event is MirrorEvent.Changed },
                    onSynced = {
                        delay(LAG)
                        client.write(THIRD to "1")
                    },
                )
                shownEvents shouldContainExactly listOf(
                    LOADED_M_B,
                    HISTORY_PUT_M_A,
                    HISTORY_PUT_M_B,
                    "history DELETE /m/a",
                    SYNCED,
                    PUT_M_C,
                )
            }
        }

        test("waits for a watch that lags behind its writes") {
            withEtcd { etcd, client ->
                val from = client.write(FIRST to "1")
                client.write(FIRST to "2")
                client.write(SECOND to "1")
                etcd.faults.delayWatch(LAG)
                val events = client.mirror(PREFIX.bytes) {
                    historyFrom = from
                    isProgressNotified = true
                }
                events.shownUntil(isLast = { event -> event is MirrorEvent.Progress }) shouldContainExactly listOf(
                    LOADED_M_A,
                    LOADED_M_B,
                    HISTORY_PUT_M_A,
                    HISTORY_PUT_M_B,
                    SYNCED,
                    PROGRESS,
                )
            }
        }

        test("is skipped when etcd compacted its start, which a warning below kvant.sync.mirror tells") {
            val logger = RecordingLogger()
            withEtcd(configure = { this.logger = logger }) { etcd, client ->
                val from = client.write(FIRST to "1")
                client.write(FIRST to "2")
                val current = client.write(SECOND to "1")
                etcd.faults.compact(current)
                val events = client.mirror(PREFIX.bytes) { historyFrom = from }
                val shownEvents = events.shownUntil(
                    isLast = { event -> event is MirrorEvent.Changed },
                    onSynced = { client.write(THIRD to "1") },
                )
                shownEvents shouldContainExactly listOf(LOADED_M_A, LOADED_M_B, SYNCED, PUT_M_C)
                val skipped = logger.records.single { record -> record.logger == LoggerName("kvant.sync.mirror") }
                skipped.level shouldBe LogLevel.Warn
                skipped.fields["revision"] shouldBe LogValue.Integer(current)
            }
        }

        test("fails the mirror when its watch fails otherwise than by a compaction") {
            withEtcd { etcd, client ->
                val from = client.write(FIRST to "1")
                client.write(FIRST to "2")
                etcd.faults.fail(ServerError.PERMISSION_DENIED, method = WATCH)
                val failure = shouldThrow<EtcdException> { client.mirror(PREFIX.bytes) { historyFrom = from }.toList() }
                failure.failure.shouldBeInstanceOf<EtcdFailure.Server>()
            }
        }

        test("fails the mirror when etcd compacts the revisions it still has to follow after it is synced") {
            withEtcd { etcd, client ->
                val from = client.write(FIRST to "1")
                client.write(FIRST to "2")
                val events = client.mirror(PREFIX.bytes) { historyFrom = from }
                val failure = shouldThrow<EtcdException> {
                    events.shownUntil(
                        isLast = { false },
                        onSynced = {
                            client.write(OTHER to "1")
                            val latest = client.write(OTHER to "2")
                            etcd.faults.compact(latest)
                            etcd.faults.breakStreams()
                        },
                    )
                }
                failure.failure.shouldBeInstanceOf<EtcdFailure.Compacted>()
            }
        }

        test("is empty when it starts at the revision of the snapshot") {
            withClients(count = 1) { [client] ->
                val current = client.write(FIRST to "1")
                val events = client.mirror(PREFIX.bytes) {
                    revision = current
                    historyFrom = current
                }
                val taken = events.take(2).toList()
                taken.map(::shown) shouldContainExactly listOf(LOADED_M_A, SYNCED)
            }
        }

        test("refuses a start that is negative or past the revision") {
            withClients(count = 1) { [client] ->
                shouldThrow<ValidationException> { client.mirror(PREFIX.bytes) { historyFrom = -1L } }
                val failure = shouldThrow<ValidationException> {
                    client.mirror(PREFIX.bytes) {
                        revision = 2L
                        historyFrom = 3L
                    }
                }
                failure.report.violations.size shouldBe 1
            }
        }
    }

    context("a mirror that reports progress") {
        test("reports progress after it is synced at every request, on a stream of its own") {
            withClients(count = 1) { [client] ->
                val written = client.write(FIRST to "1")
                val events = client.mirror(PREFIX.bytes) {
                    isProgressNotified = true
                    isIsolated = true
                    progressRequests = repeatedly()
                }
                val taken = events.take(4).toList()
                taken.take(2).map(::shown) shouldContainExactly listOf(LOADED_M_A, SYNCED)
                val reported = taken.drop(2).map { event -> event.shouldBeInstanceOf<MirrorEvent.Progress>() }
                reported.forEach { progress -> progress.revision shouldBeGreaterThanOrEqualTo written }
            }
        }

        test("reports nothing of the progress it asks for unless it is notified") {
            withClients(count = 1) { [client] ->
                client.write(FIRST to "1")
                val events = client.mirror(PREFIX.bytes) { progressRequests = repeatedly() }
                val shownEvents = events.shownUntil(
                    isLast = { event -> event is MirrorEvent.Changed },
                    onSynced = {
                        delay(LAG)
                        client.write(SECOND to "1")
                    },
                )
                shownEvents shouldNotContain PROGRESS
            }
        }
    }

    test("the history and progress of a mirror compare by their content") {
        withClients(count = 1) { [client] ->
            val from = client.write(FIRST to "1")
            client.write(FIRST to "2")
            val events = client.mirror(PREFIX.bytes) { historyFrom = from }
            val taken = events.take(2).toList()
            val history = taken.last() as MirrorEvent.History
            history shouldBe MirrorEvent.History(history.event)
            history.hashCode() shouldBe history.event.hashCode()
            history shouldNotBe MirrorEvent.Changed(history.event)
            history.toString() shouldContain "History("
            MirrorEvent.Progress(1L) shouldBe MirrorEvent.Progress(1L)
            MirrorEvent.Progress(1L) shouldNotBe MirrorEvent.Progress(2L)
            MirrorEvent.Progress(1L) shouldNotBe MirrorEvent.Synced(1L)
            MirrorEvent.Progress(1L).hashCode() shouldBe 1L.hashCode()
            MirrorEvent.Progress(1L).toString() shouldBe "Progress(revision=1)"
            val settings = MirrorBuilder().build()
            settings.toString() shouldContain "historyFrom=0"
            settings.toString() shouldContain "isProgressRequested=false"
            val requesting = MirrorBuilder()
            requesting.progressRequests = repeatedly()
            requesting.build().toString() shouldContain "isProgressRequested=true"
        }
    }
})
