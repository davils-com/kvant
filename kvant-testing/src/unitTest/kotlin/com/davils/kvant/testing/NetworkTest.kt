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

package com.davils.kvant.testing

import com.davils.krypt.tls.ClientAuthentication
import com.davils.krypt.tls.TlsContext
import com.davils.krypt.tls.TlsRole
import com.davils.krypt.tls.tls
import com.davils.kvant.core.config.ClientConfigurationBuilder
import com.davils.kvant.core.endpoint.EndpointScheme
import com.davils.kvant.testing.fixture.valueOf
import com.davils.kvant.testing.fixture.write
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.coroutineScope

private const val LOCALHOST: String = "localhost"

private suspend fun serverOf(pki: TestPki, authentication: ClientAuthentication): TlsContext {
    val identity = pki.server(LOCALHOST, "127.0.0.1")
    val configuration = tls(TlsRole.Server, pki.crypto) {
        identities = listOf(identity)
        applicationProtocols = listOf("h2")
        clientAuthentication = authentication
        trust { anchors = listOf(pki.anchor) }
    }
    return TlsContext(configuration)
}

class NetworkTest : FunSpec({
    test("members are served over plaintext TCP") {
        testEtcd { isServedOverNetwork = true }.use { etcd ->
            val member = etcd.members.single()
            member.endpoint.scheme shouldBe EndpointScheme.HTTP
            coroutineScope {
                etcd.client(this).use { client ->
                    client.write("/n" to "1")
                    client.valueOf("/n") shouldBe "1"
                }
            }
        }
    }

    context("members are served over TLS") {
        withData(
            nameFn = { authentication -> "with client authentication $authentication" },
            listOf(ClientAuthentication.Required, ClientAuthentication.Requested, ClientAuthentication.None),
        ) { authentication ->
            val pki = testPki()
            val identity = pki.client("app")
            val server = serverOf(pki, authentication)
            testEtcd { tls = server }.use { etcd ->
                val member = etcd.members.single()
                member.endpoint.scheme shouldBe EndpointScheme.HTTPS
                val trusting: ClientConfigurationBuilder.() -> Unit = {
                    tls(pki.crypto) {
                        identities = listOf(identity)
                        trust { anchors = listOf(pki.anchor) }
                    }
                }
                coroutineScope {
                    etcd.client(this, configure = trusting).use { connected ->
                        connected.write("/t" to "1")
                        connected.valueOf("/t") shouldBe "1"
                    }
                }
            }
        }
    }
})
