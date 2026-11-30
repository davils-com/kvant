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

import com.davils.krypt.core.SecretText
import com.davils.kvant.core.auth.PermissionType
import com.davils.kvant.core.config.ClientConfigurationBuilder
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.fixture.ServerTls
import com.davils.kvant.core.fixture.VERSIONS
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.fixture.etcdCluster
import com.davils.kvant.core.fixture.valueOf
import com.davils.kvant.testing.TestPki
import com.davils.kvant.testing.testPki
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.time.Duration.Companion.seconds

private const val ROOT: String = "root"
private const val READER: String = "reader"
private val LATEST: String = VERSIONS.last()

private fun impatient(): ClientConfigurationBuilder.() -> Unit = {
    timeouts {
        connect = 2.seconds
        call = 5.seconds
    }
    resilience { retry { maxAttempts = 1 } }
}

private suspend fun certified(pki: TestPki, user: String): ClientConfigurationBuilder.() -> Unit {
    val identity = pki.client(user)
    return {
        tls(pki.crypto) {
            identities = listOf(identity)
            trust { anchors = listOf(pki.anchor) }
        }
        certificate()
    }
}

class SecurityIntegrationTest : FunSpec({
    test("a member that requires client certificates authenticates users by their common name") {
        val pki = testPki()
        etcdCluster(LATEST, tls = ServerTls.of(pki, isClientAuthRequired = true)).use { cluster ->
            coroutineScope {
                cluster.client(this, configure = certified(pki, ROOT)).use { root ->
                    root.auth.users.add(ROOT, password = null)
                    root.auth.roles.add(ROOT)
                    root.auth.users.grantRole(user = ROOT, role = ROOT)
                    root.auth.users.add(READER, password = null)
                    root.auth.roles.add(READER)
                    root.auth.roles.grantPermission(
                        role = READER,
                        type = PermissionType.READ,
                        key = "/r/".bytes,
                    ) { prefix() }
                    root.auth.users.grantRole(user = READER, role = READER)
                    root.auth.enable()
                    root.kv.put(key = "/r/a".bytes, value = "1".bytes)
                }
                cluster.client(this, configure = certified(pki, READER)).use { reader ->
                    reader.valueOf("/r/a") shouldBe "1"
                    val refused = shouldThrow<EtcdException> { reader.kv.put(key = "/r/a".bytes, value = "2".bytes) }
                    (refused.failure as EtcdFailure.Server).error shouldBe ServerError.PERMISSION_DENIED
                }
                val anonymous: ClientConfigurationBuilder.() -> Unit = {
                    tls(pki.crypto) { trust { anchors = listOf(pki.anchor) } }
                    impatient()()
                }
                cluster.client(this, configure = anonymous).use { stranger ->
                    shouldThrow<EtcdException> { stranger.kv.get("/r/a".bytes) }
                }
            }
        }
    }

    test("a member whose certificate the client does not trust is not reached") {
        val pki = testPki()
        val other = testPki()
        etcdCluster(LATEST, tls = ServerTls.of(pki, isClientAuthRequired = false)).use { cluster ->
            coroutineScope {
                val untrusting: ClientConfigurationBuilder.() -> Unit = {
                    tls(other.crypto) { trust { anchors = listOf(other.anchor) } }
                    impatient()()
                }
                cluster.client(this, configure = untrusting).use { client ->
                    shouldThrow<EtcdException> { client.kv.get("/k".bytes) }.failure shouldBe EtcdFailure.Unreachable
                }
                val trusting: ClientConfigurationBuilder.() -> Unit = {
                    tls(
                        pki.crypto,
                    ) { trust { anchors = listOf(pki.anchor) } }
                }
                cluster.client(this, configure = trusting).use { client ->
                    client.kv.put(key = "/k".bytes, value = "1".bytes)
                    client.kv.get("/k".bytes).count shouldBe 1L
                }
            }
        }
    }

    test("a password client gets a new token when etcd expired its token") {
        val pki = testPki()
        val tls = ServerTls.of(pki, isClientAuthRequired = false)
        etcdCluster(LATEST, tls = tls, flags = listOf("--auth-token=simple", "--auth-token-ttl=1")).use { cluster ->
            coroutineScope {
                val trusting: ClientConfigurationBuilder.() -> Unit = {
                    tls(
                        pki.crypto,
                    ) { trust { anchors = listOf(pki.anchor) } }
                }
                cluster.client(this, configure = trusting).use { admin ->
                    admin.auth.users.add(ROOT, SecretText.of(ROOT))
                    admin.auth.roles.add(ROOT)
                    admin.auth.users.grantRole(user = ROOT, role = ROOT)
                    admin.auth.enable()
                    shouldThrow<EtcdException> { admin.kv.get("/k".bytes) }
                }
                val password: ClientConfigurationBuilder.() -> Unit = {
                    trusting()
                    password(ROOT, SecretText.of(ROOT))
                }
                cluster.client(this, configure = password).use { root ->
                    root.kv.put(key = "/k".bytes, value = "1".bytes)
                    delay(3.seconds)
                    root.valueOf("/k") shouldBe "1"
                    val watch = root.watcher.watch("/k".bytes) { startRevision = 1L }
                    delay(3.seconds)
                    watch.first().events.size shouldBe 1
                }
            }
        }
    }
})
