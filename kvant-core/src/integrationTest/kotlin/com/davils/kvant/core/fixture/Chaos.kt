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

import com.davils.kvant.core.EtcdClient
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import kotlinx.coroutines.delay
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.decodeToString
import kotlinx.io.bytestring.encodeToByteString
import kotlin.time.Duration

val String.bytes: ByteString get() = encodeToByteString()

val ByteString.text: String get() = decodeToString()

suspend fun EtcdCluster.leaderOf(client: EtcdClient): EtcdNode {
    val status = client.maintenance.status()
    return nodes.first { node -> client.memberIdOf(node) == status.leader }
}

suspend fun EtcdNode.pausedFor(duration: Duration) {
    pause()
    try {
        delay(duration)
    } finally {
        unpause()
    }
}

suspend fun EtcdClient.increment(key: ByteString, tally: Tally) {
    var isSettled = false
    while (!isSettled) {
        isSettled = try {
            attempted(key, tally)
        } catch (expectedFailure: EtcdException) {
            if (expectedFailure.failure is EtcdFailure.OutcomeUnknown) tally.lose()
            expectedFailure.failure is EtcdFailure.OutcomeUnknown
        }
    }
}

private suspend fun EtcdClient.attempted(key: ByteString, tally: Tally): Boolean {
    val read = kv.get(key)
    val current = read.kvs.single()
    val next = current.value.text.toInt() + 1
    val result = kv.txn {
        whenever { modRevision(key) eq current.modRevision }
        then { put(key = key, value = next.toString().bytes) }
    }
    if (result.isSucceeded) tally.confirm()
    return result.isSucceeded
}

suspend fun EtcdClient.memberIdOf(node: EtcdNode): Long {
    val status = maintenance.status(node.endpoint)
    return status.header.memberId
}

suspend fun EtcdClient.valueOf(key: String): String? {
    val result = kv.get(key.bytes)
    val found = result.kvs.singleOrNull()
    return found?.run { value.text }
}
