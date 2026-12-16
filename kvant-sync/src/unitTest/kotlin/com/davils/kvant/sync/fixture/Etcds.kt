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

package com.davils.kvant.sync.fixture

import com.davils.kvant.core.EtcdClient
import com.davils.kvant.core.config.ClientConfigurationBuilder
import com.davils.kvant.testing.TestEtcd
import com.davils.kvant.testing.testEtcd
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeout
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.decodeToString
import kotlinx.io.bytestring.encodeToByteString
import kotlin.time.Duration.Companion.seconds

private val TEST_TIMEOUT = 30.seconds

val String.bytes: ByteString get() = encodeToByteString()

val ByteString.text: String get() = decodeToString()

suspend fun withClients(count: Int, block: suspend CoroutineScope.(List<EtcdClient>) -> Unit) {
    testEtcd().use { first ->
        testEtcd().use { second ->
            coroutineScope {
                first.client(this).use { one ->
                    second.client(this).use { two -> withTimeout(TEST_TIMEOUT) { block(listOf(one, two).take(count)) } }
                }
            }
        }
    }
}

suspend fun withEtcd(
    configure: ClientConfigurationBuilder.() -> Unit = {},
    block: suspend CoroutineScope.(TestEtcd, EtcdClient) -> Unit,
) {
    testEtcd().use { etcd ->
        coroutineScope {
            etcd.client(this, configure = configure).use { client -> withTimeout(TEST_TIMEOUT) { block(etcd, client) } }
        }
    }
}

suspend fun EtcdClient.write(entry: Pair<String, String>): Long {
    val written = kv.put(key = entry.first.bytes, value = entry.second.bytes)
    return written.header.revision
}
