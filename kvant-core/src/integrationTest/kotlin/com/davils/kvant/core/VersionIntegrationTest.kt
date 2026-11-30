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
import com.davils.kvant.core.fixture.OLD_VERSION
import com.davils.kvant.core.fixture.VERSIONS
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.fixture.etcdCluster
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

class VersionIntegrationTest : FunSpec({
    test("a member older than the supported minimum is refused unless the client accepts it") {
        etcdCluster(OLD_VERSION).use { cluster ->
            coroutineScope {
                val refusing = cluster.client(this) {
                    timeouts { connect = 2.seconds }
                    resilience { retry { maxAttempts = 1 } }
                }
                refusing.use { client -> shouldThrow<EtcdException> { client.kv.get("/k".bytes) } }
                cluster.client(this) { version { isOlderRefused = false } }.use { client ->
                    client.kv.put(key = "/k".bytes, value = "1".bytes)
                    client.kv.get("/k".bytes).count shouldBe 1L
                }
            }
        }
    }

    test("a lease that is not kept alive expires with its keys") {
        etcdCluster(VERSIONS.last()).use { cluster ->
            coroutineScope {
                cluster.client(this).use { client ->
                    val lease = client.leases.grant(2.seconds)
                    client.kv.put(key = "/lease".bytes, value = "1".bytes) { this.lease = lease.id }
                    delay(5.seconds)
                    client.kv.get("/lease".bytes).count shouldBe 0L
                    client.leases.timeToLive(lease.id).isExpired shouldBe true
                }
            }
        }
    }
})
