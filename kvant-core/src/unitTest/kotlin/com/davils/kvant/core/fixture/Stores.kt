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

package com.davils.kvant.core.fixture

import com.davils.kvant.core.kv.GetResult
import com.davils.kvant.core.kv.KeyValue
import com.davils.kvant.core.kv.KeyValueStore
import com.davils.kvant.core.lease.Leases
import com.davils.kvant.core.watch.WatchBuilder
import com.davils.kvant.core.watch.WatchEvent
import com.davils.kvant.core.watch.WatchResponse
import com.davils.kvant.core.watch.Watcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.transform
import kotlin.time.Duration

suspend fun KeyValueStore.write(entry: Pair<String, String>): Long {
    val result = put(key = entry.first.bytes, value = entry.second.bytes)
    return result.header.revision
}

suspend fun KeyValueStore.valueOf(key: String): String? {
    val result = get(key.bytes)
    return result.kvs.singleOrNull().valueText
}

suspend fun KeyValueStore.countOf(key: String): Long = get(key.bytes).count

suspend fun KeyValueStore.nextRevision(): Long {
    val result = get("/".bytes)
    return result.header.revision + 1
}

fun Flow<WatchResponse>.events(count: Int): Flow<WatchEvent> {
    val events = transform { response -> response.events.forEach { event -> emit(event) } }
    return events.take(count)
}

suspend fun Watcher.eventsOf(key: String, count: Int, configure: WatchBuilder.() -> Unit = {}): List<WatchEvent> {
    val responses = watch(key.bytes, configure)
    return responses.events(count).toList()
}

suspend fun Watcher.responsesOf(key: String, count: Int, configure: WatchBuilder.() -> Unit = {}): List<WatchResponse> {
    val responses = watch(key.bytes, configure)
    return responses.take(count).toList()
}

val GetResult.only: KeyValue get() = kvs.single()

val KeyValue?.valueText: String? get() = this?.run { value.text }

val List<WatchEvent>.onlyValue: String?
    get() {
        val event = single()
        return event.kv.valueText
    }

suspend fun Leases.renewals(id: Long, count: Int): List<Duration> {
    val renewals = keepAlive(id)
    return renewals.take(count).toList()
}
