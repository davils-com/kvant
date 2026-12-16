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

import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.namespace.Namespace
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.io.bytestring.ByteString

/**
 * Mirrors every key under [prefix]: emits each key of a snapshot read in pages at one revision, then, if
 * [MirrorBuilder.historyFrom] is set, the changes that led to it as [MirrorEvent.History], then
 * [MirrorEvent.Synced], then every change after that revision, without a gap and without a duplicate, as etcd's
 * `mirror.Syncer` does it. With [MirrorBuilder.isProgressNotified] it also reports [MirrorEvent.Progress], a revision
 * the mirror has seen every change up to.
 *
 * The flow reads nothing until it is collected and ends when the collector stops; a compacted revision, while the
 * snapshot pages or the watch catches up, fails it with [com.davils.kvant.core.failure.EtcdException], and so does a
 * snapshot of more than [MirrorBuilder.maxKeys] keys, with [ClientViolationCodes.TOO_MANY_KEYS], before the first key
 * past the bound is emitted. While the warm history is replayed, the mirror asks etcd for progress on its stream
 * until it is synced; on the shared stream, the other watches of the client may see those notifications too.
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
        loaded(namespace = this@mirror, prefix = prefix, revision = revision, settings = settings)
        val follower = Follower(collector = this, revision = revision, isProgressReported = settings.isProgressNotified)
        try {
            followed(prefix = prefix, revision = revision, settings = settings, follower = follower)
        } catch (failure: EtcdException) {
            val isHistorySkipped = failure.failure is EtcdFailure.Compacted &&
                !follower.isSynced &&
                !follower.isHistoryStarted
            if (!isHistorySkipped) throw failure
            MirrorLog(this@mirror).historySkipped(settings.historyFrom, revision)
            live(prefix = prefix, revision = revision, settings = settings, follower = follower)
        }
    }
}

private suspend fun Namespace.followed(
    prefix: ByteString,
    revision: Long,
    settings: MirrorSettings,
    follower: Follower,
) {
    val isHistoryWanted = settings.historyFrom in 1L until revision
    if (!isHistoryWanted) return live(prefix = prefix, revision = revision, settings = settings, follower = follower)
    val requests = listOfNotNull(follower.nudges, settings.progressRequests).merge()
    watched(
        prefix = prefix,
        start = settings.historyFrom + 1,
        settings = settings,
        follower = follower,
        requests = requests,
    )
}

private suspend fun Namespace.live(prefix: ByteString, revision: Long, settings: MirrorSettings, follower: Follower) {
    follower.synced()
    watched(
        prefix = prefix,
        start = revision + 1,
        settings = settings,
        follower = follower,
        requests = settings.progressRequests,
    )
}

private suspend fun FlowCollector<MirrorEvent>.loaded(
    namespace: Namespace,
    prefix: ByteString,
    revision: Long,
    settings: MirrorSettings,
) {
    var count = 0
    val snapshot = namespace.kv.list(prefix) {
        pageSize = minOf(a = settings.pageSize, b = settings.maxKeys + 1)
        this.revision = revision
    }
    snapshot.collect { kv ->
        count += 1
        if (count > settings.maxKeys) throw EtcdException(EtcdFailure.Refused(ClientViolationCodes.TOO_MANY_KEYS))
        emit(MirrorEvent.Loaded(kv))
    }
}

private suspend fun Namespace.watched(
    prefix: ByteString,
    start: Long,
    settings: MirrorSettings,
    follower: Follower,
    requests: Flow<Unit>?,
) {
    val changes = watcher.watch(prefix) {
        prefix()
        startRevision = start
        isPreviousReturned = settings.isPreviousReturned
        isProgressNotified = settings.isProgressNotified
        isIsolated = settings.isIsolated
        progressRequests = requests
    }
    changes.collect { response -> follower.received(response) }
}

private suspend fun Namespace.latestRevision(prefix: ByteString): Long {
    val counted = kv.get(prefix) {
        prefix()
        isCountOnly = true
    }
    return counted.header.revision
}
