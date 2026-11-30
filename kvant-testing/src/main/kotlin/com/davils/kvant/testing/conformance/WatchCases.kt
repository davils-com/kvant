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

package com.davils.kvant.testing.conformance

import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.watch.WatchEvent
import com.davils.kvant.core.watch.WatchEventType
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.time.Duration.Companion.milliseconds

private val PROGRESS_INTERVAL = 100.milliseconds

internal val WATCH_CASES: List<ConformanceCase> = listOf(
    ConformanceCase("a watch replays puts and deletes in order with their previous values") {
        val start = revision() + 1
        write("w" to "1")
        write("w" to "2")
        kv.delete(key("w"))
        val events = eventsOf("w", count = 3) {
            startRevision = start
            isPreviousReturned = true
        }
        val types = events.map(WatchEvent::type)
        expectEqual(
            actual = types,
            expected = listOf(WatchEventType.PUT, WatchEventType.PUT, WatchEventType.DELETE),
            what = "the types of the events",
        )
        val previous = events.map { event -> event.previous?.value }
        expectEqual(actual = previous, expected = listOf(null, value("1"), value("2")), what = "the previous values")
    },
    ConformanceCase("a watch of a prefix leaves out the puts it filters") {
        val start = revision() + 1
        write("f/a" to "1")
        kv.delete(key("f/a"))
        val events = eventsOf("f/", count = 1) {
            prefix()
            startRevision = start
            isPutIgnored = true
        }
        expectEqual(
            actual = events.map(WatchEvent::type),
            expected = listOf(WatchEventType.DELETE),
            what = "the events",
        )
    },
    ConformanceCase("a watch from a compacted revision fails with the compaction") {
        val old = write("k" to "1")
        val current = write("k" to "2")
        kv.compact(current)
        val failure = expectFailure { eventsOf("k", count = 1) { startRevision = old } }
        expectEqual(actual = failure, expected = EtcdFailure.Compacted(current), what = "the failure of the watch")
    },
    ConformanceCase("a watch reports its progress on request") {
        val progress = coroutineScope {
            val watched = async(start = CoroutineStart.UNDISPATCHED) {
                val responses = space.watcher.watch(key("g"))
                responses.first { response -> response.isProgressNotify }
            }
            patiently {
                while (!watched.isCompleted) {
                    space.watcher.requestProgress()
                    delay(PROGRESS_INTERVAL)
                }
            }
            watched.await()
        }
        expectAbove(actual = progress.header.revision, floor = 0L, what = "the revision of a progress report")
    },
    ConformanceCase("watches of one stream each see their own keys") {
        val start = revision() + 1
        write("s/a" to "1")
        write("s/b" to "2")
        val both = coroutineScope {
            val first = async { eventsOf("s/a", count = 1) { startRevision = start } }
            val second = async { eventsOf("s/b", count = 1) { startRevision = start } }
            listOf(first, second).map { watched ->
                val event = watched.await().single()
                event.kv.key
            }
        }
        expectEqual(actual = both, expected = listOf(key("s/a"), key("s/b")), what = "the keys of the watches")
    },
)
