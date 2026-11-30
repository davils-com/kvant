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

import com.davils.kvant.core.namespace.Namespace
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.io.bytestring.ByteString

/**
 * Mirrors every key under [prefix]: emits each key of a snapshot read in pages at one revision, then
 * [MirrorEvent.Synced], then every change after that revision, without a gap and without a duplicate, as etcd's
 * `mirror.Syncer` does it.
 *
 * The flow reads nothing until it is collected and ends when the collector stops; a compacted revision, while the
 * snapshot pages or the watch catches up, fails it with [com.davils.kvant.core.failure.EtcdException].
 *
 * @receiver the client or namespace the keys live in.
 * @param prefix the prefix of the mirrored keys, not empty.
 * @param configure configures the mirror.
 * @return the events of the mirror.
 * @throws IllegalArgumentException if the prefix is empty.
 * @throws com.davils.kore.core.validation.report.ValidationException if the configuration is invalid.
 * @since 1.0.0
 */
public fun Namespace.mirror(prefix: ByteString, configure: MirrorBuilder.() -> Unit = {}): Flow<MirrorEvent> {
    require(prefix.size > 0) { "A mirror needs a prefix" }
    val builder = MirrorBuilder()
    builder.configure()
    val settings = builder.build()
    return flow {
        val revision = settings.revision.takeIf { it > 0L } ?: latestRevision(prefix)
        val snapshot = kv.list(prefix) {
            pageSize = settings.pageSize
            this.revision = revision
        }
        snapshot.collect { kv -> emit(MirrorEvent.Loaded(kv)) }
        emit(MirrorEvent.Synced(revision))
        val changes = watcher.watch(prefix) {
            prefix()
            startRevision = revision + 1
            isPreviousReturned = settings.isPreviousReturned
        }
        changes.collect { response -> response.events.forEach { event -> emit(MirrorEvent.Changed(event)) } }
    }
}

private suspend fun Namespace.latestRevision(prefix: ByteString): Long {
    val counted = kv.get(prefix) {
        prefix()
        isCountOnly = true
    }
    return counted.header.revision
}
