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

package com.davils.kvant.testing.internal

import kotlinx.io.bytestring.ByteString
import java.util.TreeMap

internal class FakeStore {
    private val history: TreeMap<ByteString, MutableList<Version>> = TreeMap(Keys.ORDER)
    private val log: MutableList<FakeEvent> = mutableListOf()
    private var pending: Long = 0L

    var revision: Long = 1L
        private set

    var compactRevision: Long = 0L
        private set

    val events: List<FakeEvent> get() = log.toList()

    fun write(block: (Long) -> Unit): Long {
        pending = revision + 1
        block(pending)
        val isWritten = log.lastOrNull()?.revision == pending
        if (isWritten) revision = pending
        pending = 0L
        return revision
    }

    fun range(key: ByteString, end: ByteString, at: Long): List<Version> {
        val readAt = at.takeIf { it > 0L } ?: revision
        val keys = history.keys.filter { candidate -> Keys.inRange(key = candidate, start = key, end = end) }
        return keys.mapNotNull { candidate -> latest(candidate, readAt) }
    }

    fun latest(key: ByteString, at: Long = revision): Version? {
        val versions = history[key] ?: return null
        val found = versions.lastOrNull { version -> version.modRevision <= at }
        return found?.takeUnless(Version::isTombstone)
    }

    fun put(key: ByteString, value: ByteString, lease: Long, at: Long): FakeEvent {
        val previous = latest(key, at)
        val created = previous?.createRevision ?: at
        val version = Version(
            key = key,
            value = value,
            createRevision = created,
            modRevision = at,
            version = (previous?.version ?: 0L) + 1,
            lease = lease,
            isTombstone = false,
        )
        return recorded(version, previous)
    }

    fun delete(key: ByteString, end: ByteString, at: Long): List<FakeEvent> {
        val removed = range(key, end, at)
        return removed.map { previous ->
            val tombstone = Version(
                key = previous.key,
                value = ByteString(),
                createRevision = 0L,
                modRevision = at,
                version = 0L,
                lease = 0L,
                isTombstone = true,
            )
            recorded(tombstone, previous)
        }
    }

    fun compact(target: Long) {
        compactRevision = target
        log.removeAll { event -> event.revision < target }
        history.values.forEach { versions ->
            val keep = versions.indexOfLast { version -> version.modRevision <= target }
            if (keep > 0) versions.subList(fromIndex = 0, toIndex = keep).clear()
        }
    }

    fun eventsSince(start: Long): List<FakeEvent> = log.filter { event -> event.revision >= start }

    fun snapshot(): List<Version> = history.keys.mapNotNull { key -> latest(key) }

    private fun recorded(version: Version, previous: Version?): FakeEvent {
        history.getOrPut(version.key) { mutableListOf() } += version
        val event = FakeEvent(version, previous)
        log += event
        return event
    }
}
