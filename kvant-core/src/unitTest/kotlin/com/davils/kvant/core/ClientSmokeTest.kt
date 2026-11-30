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

package com.davils.kvant.core

import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.namespace.namespaced
import com.davils.kvant.testing.testEtcd
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withTimeout
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString
import kotlin.time.Duration.Companion.seconds

private val KEY: ByteString = "/smoke/key".encodeToByteString()
private val VALUE: ByteString = "value".encodeToByteString()
private val TIMEOUT = 10.seconds

class ClientSmokeTest : FunSpec({
    test("a client writes, reads, transacts, watches and leases against the fake") {
        testEtcd { members = 3 }.use { etcd ->
            coroutineScope {
                val client = etcd.client(this)
                try {
                    withTimeout(TIMEOUT) {
                        client.kv.put(KEY, VALUE)
                        client.kv.get(KEY).kvs.single().value shouldBe VALUE
                        val txn = client.kv.txn {
                            whenever { version(KEY) eq 1L }
                            then { put(KEY, "next".encodeToByteString()) }
                            otherwise { get(KEY) }
                        }
                        txn.isSucceeded shouldBe true
                        val watched = async { client.watcher.watch(KEY).take(1).toList() }
                        kotlinx.coroutines.delay(200)
                        client.kv.put(KEY, VALUE)
                        watched.await().single().events.single().kv.value shouldBe VALUE
                        val lease = client.leases.grant(5.seconds)
                        client.kv.put("/smoke/leased".encodeToByteString(), VALUE) { this.lease = lease.id }
                        client.leases.keepAlive(lease.id).first() shouldBe 5.seconds
                        client.leases.revoke(lease.id)
                        client.kv.get("/smoke/leased".encodeToByteString()).kvs shouldBe emptyList()
                        val inner = client.namespaced("/smoke/")
                        inner.kv.get("key".encodeToByteString()).kvs.single().key shouldBe "key".encodeToByteString()
                        client.kv.list("/smoke/".encodeToByteString()) { pageSize = 1 }.toList().size shouldBe 1
                        client.kv.delete(KEY).deleted shouldBe 1L
                        val failure = shouldThrow<EtcdException> { client.kv.get(KEY) { revision = 1_000_000L } }
                        failure.failure.shouldBeInstanceOf<EtcdFailure.Server>()
                    }
                } finally {
                    client.shutdown()
                }
            }
        }
    }
})
