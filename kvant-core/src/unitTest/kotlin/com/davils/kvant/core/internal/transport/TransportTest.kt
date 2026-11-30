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

package com.davils.kvant.core.internal.transport

import com.davils.krypt.tls.ClientAuthentication
import com.davils.krypt.tls.TlsContext
import com.davils.krypt.tls.TlsRole
import com.davils.krypt.tls.tls
import com.davils.kvant.core.config.ClientConfigurationBuilder
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.fixture.countOf
import com.davils.kvant.core.fixture.write
import com.davils.kvant.testing.TestPki
import com.davils.kvant.testing.testEtcd
import com.davils.kvant.testing.testPki
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.coroutineScope
import java.util.concurrent.Executors
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val KEY: String = "/net"
private const val LOCALHOST: String = "localhost"
private const val LOOPBACK: String = "127.0.0.1"

private val singleThreaded: ClientConfigurationBuilder.() -> Unit = {
    ioThreads = 1
    threadFactory = Executors.defaultThreadFactory()
}

private fun ClientConfigurationBuilder.impatient() {
    timeouts {
        connect = 500.milliseconds
        call = 2.seconds
    }
    resilience { retry { maxAttempts = 1 } }
}

private suspend fun serverOf(pki: TestPki, authentication: ClientAuthentication): TlsContext {
    val identity = pki.server(LOCALHOST, LOOPBACK)
    val configuration = tls(TlsRole.Server, pki.crypto) {
        identities = listOf(identity)
        applicationProtocols = listOf("h2")
        clientAuthentication = authentication
        trust { anchors = listOf(pki.anchor) }
    }
    return TlsContext(configuration)
}

class TransportTest : FunSpec({
    test("a client talks to members over plaintext TCP") {
        testEtcd {
            members = 2
            isServedOverNetwork = true
        }.use { etcd ->
            coroutineScope {
                etcd.client(this, configure = singleThreaded).use { client ->
                    client.kv.write(KEY to "1")
                    client.kv.countOf(KEY) shouldBe 1L
                    client.shutdown()
                }
            }
        }
    }

    test("a client talks to members over TLS and authenticates by its certificate") {
        val pki = testPki()
        val server = serverOf(pki, ClientAuthentication.Required)
        val identity = pki.client("app")
        testEtcd { tls = server }.use { etcd ->
            coroutineScope {
                val mutual: ClientConfigurationBuilder.() -> Unit = {
                    tls(pki.crypto) {
                        identities = listOf(identity)
                        trust { anchors = listOf(pki.anchor) }
                    }
                    certificate()
                }
                etcd.client(this, configure = mutual).use { client ->
                    client.kv.write(KEY to "1")
                    client.kv.countOf(KEY) shouldBe 1L
                }
            }
        }
    }

    test("a client without a certificate talks over TLS to members that ask for none or optionally for one") {
        val pki = testPki()
        val server = serverOf(pki, ClientAuthentication.Requested)
        testEtcd { tls = server }.use { etcd ->
            coroutineScope {
                val trusting: ClientConfigurationBuilder.() -> Unit = {
                    tls(
                        pki.crypto,
                    ) { trust { anchors = listOf(pki.anchor) } }
                }
                etcd.client(this, configure = trusting).use { client ->
                    client.kv.write(KEY to "1")
                    client.kv.countOf(KEY) shouldBe 1L
                }
            }
        }
    }

    test("a client that does not trust the members cannot reach them") {
        val pki = testPki()
        val stranger = testPki()
        val server = serverOf(pki, ClientAuthentication.None)
        testEtcd { tls = server }.use { etcd ->
            coroutineScope {
                val untrusting: ClientConfigurationBuilder.() -> Unit = {
                    tls(stranger.crypto) { trust { anchors = listOf(stranger.anchor) } }
                    impatient()
                }
                etcd.client(this, configure = untrusting).use { client ->
                    shouldThrow<EtcdException> { client.kv.countOf(KEY) }.failure shouldBe EtcdFailure.Unreachable
                }
                etcd.client(this) { impatient() }.use { client ->
                    shouldThrow<EtcdException> { client.kv.countOf(KEY) }.failure shouldBe EtcdFailure.Unreachable
                }
            }
        }
    }
})
