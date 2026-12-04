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

import com.davils.kvant.core.watch.WatchEvent
import com.davils.kvant.core.watch.WatchResponse
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private val NUDGE_INTERVAL: Duration = 200.milliseconds

internal class Follower(
    private val collector: FlowCollector<MirrorEvent>,
    private val revision: Long,
    private val isProgressReported: Boolean,
) {
    @Volatile
    var isSynced: Boolean = false
        private set

    var isHistoryStarted: Boolean = false
        private set

    val nudges: Flow<Unit> = flow {
        while (!isSynced) {
            emit(Unit)
            delay(NUDGE_INTERVAL)
        }
    }

    suspend fun synced() {
        if (isSynced) return
        isSynced = true
        collector.emit(MirrorEvent.Synced(revision))
    }

    suspend fun received(response: WatchResponse) {
        if (response.isProgressNotify) return progressed(response.header.revision)
        response.events.forEach { event -> changed(event) }
    }

    private suspend fun progressed(at: Long) {
        if (at < revision) return
        synced()
        if (isProgressReported) collector.emit(MirrorEvent.Progress(at))
    }

    private suspend fun changed(event: WatchEvent) {
        val isHistory = event.kv.modRevision <= revision
        if (isHistory) {
            isHistoryStarted = true
            return collector.emit(MirrorEvent.History(event))
        }
        synced()
        collector.emit(MirrorEvent.Changed(event))
    }
}
