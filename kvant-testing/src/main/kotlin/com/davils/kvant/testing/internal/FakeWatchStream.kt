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

private const val PROGRESS_ID: Long = -1L
private const val NO_PUT: Long = 0L
private const val NO_DELETE: Long = 1L

internal class FakeWatchStream(
    private val state: FakeState,
    private val call: ServerCall<Message, Message>,
    private val memberId: Long,
) {
    private val lock: Guard = guard()
    private val watchers: MutableMap<Long, FakeWatcher> = mutableMapOf()
    private var lastId: Long = 0L
    private var isOpen: Boolean = true

    fun received(request: Message) {
        request.child(WatchRequestMessage.CREATE_REQUEST)?.let(::created)
        request.child(WatchRequestMessage.CANCEL_REQUEST)?.let(::cancelled)
        request.child(WatchRequestMessage.PROGRESS_REQUEST)?.let { sent(response(PROGRESS_ID, emptyList())) }
    }

    fun published(events: List<FakeEvent>) {
        val current = lock.locked { watchers.values.toList() }
        current.forEach { watcher -> delivered(watcher, events) }
    }

    fun closed(status: Status) {
        lock.locked {
            if (!isOpen) return@locked
            isOpen = false
            call.close(status, Metadata())
        }
    }

    private fun created(create: Message) {
        val requested = create.long(WatchCreateRequestMessage.WATCH_ID)
        val id = requested.takeIf { it > 0L } ?: lock.locked { lastId + 1 }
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
        state.locked {
            val compacted = state.store.compactRevision
            if (start in 1L until compacted) return@locked sent(canceled(id, compacted))
            lock.locked {
                lastId = maxOf(lastId, id)
                watchers[id] = watcher
            }
            sent(
                message(WatchResponseMessage) {
                set(WatchResponseMessage.HEADER, state.header(memberId))
                set(WatchResponseMessage.WATCH_ID, id)
                set(WatchResponseMessage.CREATED, true)
            }
            )
            if (start > 0L) delivered(watcher, state.store.eventsSince(start))
        }
    }

    private fun cancelled(cancel: Message) {
        val id = cancel.long(WatchCancelRequestMessage.WATCH_ID)
        val removed = lock.locked { watchers.remove(id) } ?: return
        sent(
            message(WatchResponseMessage) {
            set(WatchResponseMessage.HEADER, state.header(memberId))
            set(WatchResponseMessage.WATCH_ID, removed.id)
            set(WatchResponseMessage.CANCELED, true)
        }
        )
    }

    private fun delivered(watcher: FakeWatcher, events: List<FakeEvent>) {
        val matching = events.filter(watcher::matches)
        if (matching.isEmpty()) return
        sent(response(watcher.id, matching.map { event -> eventOf(event, watcher.isPreviousReturned) }))
    }

    private fun canceled(id: Long, compacted: Long): Message = message(WatchResponseMessage) {
        set(WatchResponseMessage.HEADER, state.header(memberId))
        set(WatchResponseMessage.WATCH_ID, id)
        set(WatchResponseMessage.CANCELED, true)
        set(WatchResponseMessage.COMPACT_REVISION, compacted)
    }

    private fun response(id: Long, events: List<Message>): Message = message(WatchResponseMessage) {
        set(WatchResponseMessage.HEADER, state.header(memberId))
        set(WatchResponseMessage.WATCH_ID, id)
        addMessages(WatchResponseMessage.EVENTS, events)
    }

    private fun sent(response: Message) {
        lock.locked {
            if (isOpen) call.sendMessage(response)
        }
    }
}
