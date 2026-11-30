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

package com.davils.kvant.benchmark

import com.davils.kvant.core.EtcdClient
import com.davils.kvant.core.kv.GetResult
import com.davils.kvant.core.kv.PutResult
import com.davils.kvant.testing.TestEtcd
import com.davils.kvant.testing.testEtcd
import kotlinx.benchmark.Benchmark
import kotlinx.benchmark.Scope
import kotlinx.benchmark.Setup
import kotlinx.benchmark.State
import kotlinx.benchmark.TearDown
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString

private val KEY: ByteString = "/benchmark/key".encodeToByteString()
private val VALUE: ByteString = "value".encodeToByteString()

@State(Scope.Benchmark)
class ClientBenchmark {
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob())
    private var etcd: TestEtcd? = null
    private var client: EtcdClient? = null

    @Setup
    fun prepare() {
        val started = testEtcd()
        etcd = started
        val connected = started.client(scope)
        client = connected
        runBlocking { connected.kv.put(key = KEY, value = VALUE) }
    }

    @TearDown
    fun release() {
        client?.close()
        etcd?.close()
        scope.cancel()
    }

    @Benchmark
    fun put(): PutResult = runBlocking { connected().kv.put(key = KEY, value = VALUE) }

    @Benchmark
    fun get(): GetResult = runBlocking { connected().kv.get(KEY) }

    private fun connected(): EtcdClient = checkNotNull(client)
}
