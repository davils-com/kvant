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

package com.davils.kvant.testing.internal

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.concurrency.Guard
import com.davils.kore.core.concurrency.guard
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.WatchCancelRequestMessage
import com.davils.kvant.core.protocol.schema.WatchCreateRequestMessage
import com.davils.kvant.core.protocol.schema.WatchRequestMessage
import com.davils.kvant.core.protocol.schema.WatchResponseMessage
import io.grpc.Metadata
import io.grpc.ServerCall
import io.grpc.Status
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.time.TimeSource

private const val PROGRESS_ID: Long = -1L
private const val NO_PUT: Long = 0L
private const val NO_DELETE: Long = 1L
private const val REFUSED_ID: Long = -1L

internal class FakeWatchStream(
    private val state: FakeState,
    private val call: ServerCall<Message, Message>,
    private val memberId: Long,
    private val caller: Caller,
    private val isFrozen: () -> Boolean,
) {
    private val lock: Guard = guard()
    private val watchers: MutableMap<Long, FakeWatcher> = mutableMapOf()
    private var isOpen: Boolean = true
    private val delayed: ArrayDeque<Pair<TimeSource.Monotonic.ValueTimeMark, Message>> = ArrayDeque()

    fun received(request: Message) {
        request.child(WatchRequestMessage.CREATE_REQUEST)?.let(::created)
        request.child(WatchRequestMessage.CANCEL_REQUEST)?.let(::cancelled)
        if (request.has(WatchRequestMessage.PROGRESS_REQUEST)) sent(response(PROGRESS_ID, emptyList()))
    }

    fun published(events: List<FakeEvent>) {
        val current = lock.locked { watchers.values.toList() }
        current.forEach { watcher -> delivered(watcher, events) }
    }

    fun closed(status: Status) {
        lock.locked {
            if (isOpen) call.close(status, Metadata())
            isOpen = false
        }
    }

    private fun created(create: Message) {
        val requested = create.long(WatchCreateRequestMessage.WATCH_ID)
        val id = requested
        val filters = create.longs(WatchCreateRequestMessage.FILTERS)
        val watcher = FakeWatcher(
            id = id,
            key = create.bytes(WatchCreateRequestMessage.KEY),
            end = create.bytes(WatchCreateRequestMessage.RANGE_END),
            isPutIgnored = NO_PUT in filters,
            isDeleteIgnored = NO_DELETE in filters,
            isPreviousReturned = create.bool(WatchCreateRequestMessage.PREV_KV),
        )
        val start = create.long(WatchCreateRequestMessage.START_REVISION)
        state.locked { opened(watcher, start) }
    }

    private fun opened(watcher: FakeWatcher, start: Long) {
        val id = watcher.id
        val compacted = state.store.compactRevision
        val refused = refusalOf(watcher)
        if (refused != null) return sent(refusedCreation(refused))
        if (start in 1L until compacted) return sent(canceled(id, compacted, reason = ""))
        lock.locked { watchers[id] = watcher }
        sent(
            message(WatchResponseMessage) {
                set(WatchResponseMessage.HEADER, state.header(memberId))
                set(WatchResponseMessage.WATCH_ID, id)
                set(WatchResponseMessage.CREATED, true)
            },
        )
        if (start > 0L) delivered(watcher, state.store.eventsSince(start - state.replayOffset))
    }

    private fun cancelled(cancel: Message) {
        val id = cancel.long(WatchCancelRequestMessage.WATCH_ID)
        val removed = lock.locked { watchers.remove(id) } ?: return
        sent(
            message(WatchResponseMessage) {
                set(WatchResponseMessage.HEADER, state.header(memberId))
                set(WatchResponseMessage.WATCH_ID, removed.id)
                set(WatchResponseMessage.CANCELED, true)
            },
        )
    }

    private fun delivered(watcher: FakeWatcher, events: List<FakeEvent>) {
        val matching = events.filter(watcher::matches)
        if (matching.isEmpty()) return
        val chunk = state.fragmentSize.takeIf { it > 0 } ?: matching.size
        val chunks = matching.chunked(chunk)
        chunks.forEachIndexed { index, part ->
            val isFragment = index < chunks.lastIndex
            sent(response(watcher.id, part.map { event -> eventOf(event, watcher.isPreviousReturned) }, isFragment))
        }
    }

    private fun canceled(id: Long, compacted: Long, reason: String): Message = message(WatchResponseMessage) {
        set(WatchResponseMessage.HEADER, state.header(memberId))
        set(WatchResponseMessage.WATCH_ID, id)
        set(WatchResponseMessage.CANCELED, true)
        set(WatchResponseMessage.COMPACT_REVISION, compacted)
        set(WatchResponseMessage.CANCEL_REASON, reason)
    }

    private fun refusedCreation(reason: String): Message = message(WatchResponseMessage) {
        set(WatchResponseMessage.HEADER, state.header(memberId))
        set(WatchResponseMessage.WATCH_ID, REFUSED_ID)
        set(WatchResponseMessage.CREATED, true)
        set(WatchResponseMessage.CANCELED, true)
        set(WatchResponseMessage.CANCEL_REASON, reason)
    }

    private fun refusalOf(watcher: FakeWatcher): String? = try {
        state.auth.check(caller = caller, key = watcher.key, end = watcher.end, isWrite = false)
        null
    } catch (failure: FakeFailure) {
        val words = failure.status.code.name
            .split('_')
        val code = words.joinToString(separator = "") { word -> word.take(1) + word.drop(1).lowercase() }
        "rpc error: code = $code desc = ${failure.reason}"
    }

    private fun response(id: Long, events: List<Message>, isFragment: Boolean = false): Message = message(
        WatchResponseMessage,
    ) {
        set(WatchResponseMessage.HEADER, state.header(memberId))
        set(WatchResponseMessage.WATCH_ID, id)
        set(WatchResponseMessage.FRAGMENT, isFragment)
        addMessages(WatchResponseMessage.EVENTS, events)
    }

    private fun sent(response: Message) {
        if (isFrozen()) return
        val delay = state.watchDelay
        val isDelayed = lock.locked {
            val isDelayed = delay.isPositive() || delayed.isNotEmpty()
            if (isDelayed) delayed.addLast(TimeSource.Monotonic.markNow() + delay to response)
            if (!isDelayed && isOpen) call.sendMessage(response)
            isDelayed
        }
        if (!isDelayed) return
        val later = CompletableFuture.delayedExecutor(delay.inWholeNanoseconds, TimeUnit.NANOSECONDS, Runnable::run)
        later.execute(::due)
    }

    private fun isDue(): Boolean {
        val next = delayed.firstOrNull() ?: return false
        return next.first.hasPassedNow()
    }

    private fun due() {
        lock.locked {
            while (isDue()) {
                val (_, response) = delayed.removeFirst()
                if (isOpen) call.sendMessage(response)
            }
        }
    }
}
