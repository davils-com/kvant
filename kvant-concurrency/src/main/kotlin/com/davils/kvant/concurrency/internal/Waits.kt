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

package com.davils.kvant.concurrency.internal

import com.davils.kvant.concurrency.CoordinationException
import com.davils.kvant.concurrency.CoordinationFailure
import com.davils.kvant.core.kv.KeyValue
import com.davils.kvant.core.kv.SortOrder
import com.davils.kvant.core.kv.SortTarget
import com.davils.kvant.core.namespace.Namespace
import com.davils.kvant.core.watch.WatchEventType
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.io.bytestring.ByteString

internal suspend fun Namespace.awaitDeleted(key: ByteString, revision: Long) {
    val responses = watcher.watch(key) { startRevision = revision }
    responses.first { response -> response.events.any { event -> event.type == WatchEventType.DELETE } }
}

internal suspend fun Namespace.awaitPut(prefix: ByteString, revision: Long) {
    val responses = watcher.watch(prefix) {
        prefix()
        startRevision = revision
        isDeleteIgnored = true
    }
    responses.first { response -> response.events.isNotEmpty() }
}

internal suspend fun Namespace.awaitEarlierDeleted(prefix: ByteString, before: Long) {
    while (true) {
        val result = kv.get(prefix) {
            prefix()
            maxCreateRevision = before
            sort(SortTarget.CREATE, SortOrder.DESCEND)
            limit = 1L
        }
        val last = result.first() ?: return
        awaitDeleted(last.key, result.header.revision + 1)
    }
}

internal suspend fun Namespace.oldest(prefix: ByteString): Pair<KeyValue?, Long> {
    val result = kv.get(prefix) {
        prefix()
        sort(SortTarget.CREATE, SortOrder.ASCEND)
        limit = 1L
    }
    return result.first() to result.header.revision
}

internal suspend fun <T> withdrawingOnFailure(withdraw: suspend () -> Unit, block: suspend () -> T): T {
    var isDone = false
    try {
        val result = block()
        isDone = true
        return result
    } finally {
        if (!isDone) withContext(NonCancellable) { withdraw() }
    }
}

internal suspend fun Namespace.checkStillOwned(key: ByteString) {
    val current = kv.get(key)
    if (current.count == 0L) throw CoordinationException(CoordinationFailure.SessionExpired)
}
