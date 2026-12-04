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

import com.davils.kvant.core.watch.WatchEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration.Companion.milliseconds

private val REQUEST_INTERVAL = 100.milliseconds

private fun repeatedly(): Flow<Unit> = flow {
    while (true) {
        emit(Unit)
        delay(REQUEST_INTERVAL)
    }
}

internal val MIRROR_CASES: List<ConformanceCase> = listOf(
    ConformanceCase("a watch on a stream of its own reports progress when it asks for it") {
        val written = write("p" to "1")
        val progress = patiently {
            val responses = space.watcher.watch(key("q")) {
                isIsolated = true
                progressRequests = repeatedly()
            }
            responses.first { response -> response.isProgressNotify }
        }
        expectAtLeast(actual = progress.header.revision, minimum = written, what = "the revision of the progress")
    },
    ConformanceCase("a progress report of a watch that replays its history follows every replayed change") {
        val start = revision() + 1
        write("h" to "1")
        write("h" to "2")
        val last = write("h" to "3")
        val seen = mutableListOf<WatchEvent>()
        val progress = patiently {
            val responses = space.watcher.watch(key("h")) {
                startRevision = start
                isIsolated = true
                progressRequests = repeatedly()
            }
            responses.first { response ->
                seen += response.events
                response.isProgressNotify
            }
        }
        expectAtLeast(actual = progress.header.revision, minimum = last, what = "the revision of the progress")
        val values = seen.map { event -> event.kv.value }
        val expected = listOf(value("1"), value("2"), value("3"))
        expectEqual(actual = values, expected = expected, what = "the replayed values")
    },
    ConformanceCase("a watch from the revision of a compaction replays the changes from there") {
        write("c" to "1")
        val current = write("c" to "2")
        kv.compact(current)
        val events = eventsOf("c", count = 1) { startRevision = current }
        val values = events.map { event -> event.kv.value }
        expectEqual(actual = values, expected = listOf(value("2")), what = "the values replayed from the compaction")
    },
)
