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

package com.davils.kvant.core.watch

import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.fixture.eventsOf
import com.davils.kvant.core.fixture.nextRevision
import com.davils.kvant.core.fixture.responsesOf
import com.davils.kvant.core.fixture.text
import com.davils.kvant.core.fixture.valueText
import com.davils.kvant.core.fixture.withClient
import com.davils.kvant.core.fixture.withEtcd
import com.davils.kvant.core.fixture.write
import com.davils.kvant.core.namespace.namespaced
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.comparables.shouldBeGreaterThanOrEqualTo
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration.Companion.milliseconds

private val SETTLE = 300.milliseconds
private const val KEY: String = "/w/1"

private fun repeatedly(): Flow<Unit> = flow {
    while (true) {
        emit(Unit)
        delay(SETTLE)
    }
}

private fun valuesOf(events: List<WatchEvent>): List<String> = events.map { event -> event.kv.value.text }

class WatcherTest : FunSpec({
    context("a watch") {
        test("reports writes and deletions of a prefix in order, with the previous keys") {
            withClient { client ->
                val start = client.kv.nextRevision()
                val watched = async(start = CoroutineStart.UNDISPATCHED) {
                    client.watcher.eventsOf("/w/", count = 3) {
                        prefix()
                        isPreviousReturned = true
                        startRevision = start
                    }
                }
                client.kv.write(KEY to "a")
                client.kv.write(KEY to "b")
                client.kv.delete(KEY.bytes)
                val events = watched.await()
                val types = events.map(WatchEvent::type)
                types shouldContainExactly listOf(WatchEventType.PUT, WatchEventType.PUT, WatchEventType.DELETE)
                events[1].previous.valueText shouldBe "a"
                events[2].kv.key.text shouldBe KEY
            }
        }

        test("replays the history from a start revision") {
            withClient { client ->
                val first = client.kv.write("/h" to "1")
                client.kv.write("/h" to "2")
                val events = client.watcher.eventsOf("/h", count = 2) { startRevision = first }
                valuesOf(events) shouldContainExactly listOf("1", "2")
            }
        }

        test("leaves out filtered events") {
            withClient { client ->
                val start = client.kv.nextRevision()
                val watched = async(start = CoroutineStart.UNDISPATCHED) {
                    client.watcher.eventsOf("/f", count = 1) {
                        fromKey()
                        isPutIgnored = true
                        startRevision = start
                    }
                }
                client.kv.write("/f" to "1")
                client.kv.delete("/f".bytes)
                watched.await().single().type shouldBe WatchEventType.DELETE
                val next = client.kv.nextRevision()
                val deletions = async(start = CoroutineStart.UNDISPATCHED) {
                    client.watcher.eventsOf("/g", count = 1) {
                        range("/h".bytes)
                        isDeleteIgnored = true
                        isProgressNotified = true
                        startRevision = next
                    }
                }
                client.kv.write("/g" to "1")
                deletions.await().single().type shouldBe WatchEventType.PUT
            }
        }

        test("of a compacted revision fails") {
            withClient { client ->
                val first = client.kv.write("/x" to "1")
                val second = client.kv.write("/x" to "2")
                client.kv.compact(second)
                val failure = shouldThrow<EtcdException> {
                    client.watcher.eventsOf("/x", count = 1) { startRevision = first }
                }
                failure.failure shouldBe EtcdFailure.Compacted(second)
            }
        }

        test("continues without gaps or duplicates after its stream breaks") {
            withEtcd(options = { members = 2 }) { etcd, client ->
                val start = client.kv.nextRevision()
                val watched = async(start = CoroutineStart.UNDISPATCHED) {
                    client.watcher.eventsOf("/r", count = 3) { startRevision = start }
                }
                client.kv.write("/r" to "1")
                delay(SETTLE)
                etcd.faults.breakStreams()
                client.kv.write("/r" to "2")
                client.kv.write("/r" to "3")
                valuesOf(watched.await()) shouldContainExactly listOf("1", "2", "3")
            }
        }

        test("on a stream of its own reports progress when asked") {
            withClient { client ->
                val isolated = async(start = CoroutineStart.UNDISPATCHED) {
                    client.watcher.responsesOf("/i", count = 2) { isIsolated = true }
                }
                delay(SETTLE)
                client.watcher.requestProgress()
                delay(SETTLE)
                client.kv.write("/i" to "1")
                val responses = isolated.await()
                responses.first().isProgressNotify shouldBe true
                valuesOf(responses.last().events) shouldContainExactly listOf("1")
            }
        }

        test("on a stream of its own asks for progress at every request it is given") {
            withClient { client ->
                val written = client.kv.write("/p" to "1")
                val responses = client.watcher.responsesOf("/q", count = 2) {
                    isIsolated = true
                    progressRequests = repeatedly()
                }
                responses.forEach { response -> response.isProgressNotify shouldBe true }
                responses.first().header.revision shouldBeGreaterThanOrEqualTo written
            }
        }

        test("on the shared stream notifies every watch of the stream when it asks for progress") {
            withClient { client ->
                val other = async(start = CoroutineStart.UNDISPATCHED) { client.watcher.responsesOf("/o", count = 1) }
                delay(SETTLE)
                val asking = client.watcher.responsesOf("/a", count = 1) { progressRequests = repeatedly() }
                asking.single().isProgressNotify shouldBe true
                other.await().single().isProgressNotify shouldBe true
            }
        }

        test("fails when its requests for progress fail") {
            withClient { client ->
                val failure = shouldThrow<IllegalStateException> {
                    client.watcher.responsesOf("/f", count = 1) {
                        progressRequests = flow { throw IllegalStateException("no more requests") }
                    }
                }
                failure.message shouldBe "no more requests"
            }
        }

        test("inside a namespace sees its keys without the prefix") {
            withClient { client ->
                val inner = client.namespaced("/ns/")
                val start = client.kv.nextRevision()
                val watched = async(start = CoroutineStart.UNDISPATCHED) {
                    inner.watcher.eventsOf("k", count = 1) { startRevision = start }
                }
                client.kv.write("/ns/k" to "1")
                val event = watched.await().single()
                event.kv.key.text shouldBe "k"
            }
        }

        test("beyond the limit of a stream is refused") {
            withClient({ limits { maxWatchesPerStream = 1 } }) { client ->
                val first = async(start = CoroutineStart.UNDISPATCHED) { client.watcher.watch("/a".bytes).first() }
                delay(SETTLE)
                val failure = shouldThrow<EtcdException> { client.watcher.watch("/b".bytes).first() }
                failure.failure shouldBe EtcdFailure.Refused(ClientViolationCodes.TOO_MANY_WATCHES)
                first.cancel()
            }
        }

        test("refuses an invalid start revision") {
            withClient { client ->
                val failure = shouldThrow<EtcdException> {
                    client.watcher
                        .watch(
                            "/a".bytes,
                        ) { startRevision = -1L }
                        .first()
                }
                failure.failure.shouldBeInstanceOf<EtcdFailure.Refused>()
            }
        }
    }
})
