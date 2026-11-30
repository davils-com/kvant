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

package com.davils.kvant.concurrency.fixture

import com.davils.kvant.concurrency.election.Election
import com.davils.kvant.core.EtcdClient
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.decodeToString
import kotlinx.io.bytestring.encodeToByteString

val String.bytes: ByteString get() = encodeToByteString()

val ByteString.text: String get() = decodeToString()

suspend fun EtcdClient.write(entry: Pair<String, String>): Long {
    val written = kv.put(key = entry.first.bytes, value = entry.second.bytes)
    return written.header.revision
}

suspend fun EtcdClient.valueOf(key: String): String? {
    val result = kv.get(key.bytes)
    val found = result.kvs.singleOrNull()
    return found?.run { value.text }
}

suspend fun Election.leaderText(): String? {
    val leader = leader()
    return leader?.run { value.text }
}

suspend fun EtcdClient.countOf(prefix: String): Long {
    val result = kv.get(prefix.bytes) { prefix() }
    return result.count
}
