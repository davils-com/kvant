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

package com.davils.kvant.core.endpoint

import com.davils.konnect.core.port.Port
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldNotContain
import io.kotest.property.Arb
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll

private const val IPV6: String = "https://[fd00::1]:2379"
private const val SCHEME: String = "https://"

class EndpointTest : FunSpec({
    context("a valid URL") {
        withData(
            listOf(
                "https://etcd-0:2379" to "https://etcd-0:2379",
                "HTTPS://Etcd.Example.COM" to "https://etcd.example.com:2379",
                "http://10.0.0.1:12379/" to "http://10.0.0.1:12379",
                IPV6 to IPV6,
                "https://[FD00:0:0::1]" to IPV6,
            ),
        ) { (text, canonical) ->
            Endpoint.parse(text).toString() shouldBe canonical
        }
    }

    context("an invalid URL") {
        withData(
            listOf(
                "etcd:2379",
                "ftp://etcd:2379",
                SCHEME,
                "https://user@etcd:2379",
                "https://etcd:2379/path",
                "https://etcd:0",
                "https://etcd:65536",
                "https://etcd:+1",
                "https://etcd:",
                "https://etcd:12a",
                "https://-etcd:2379",
                "https://etcd-:2379",
                "https://1.2.3.256:2379",
                "https://[fd00::1:2379",
                "https://[not-ipv6]:2379",
                SCHEME + "a".repeat(64) + ":2379",
                SCHEME + "a".repeat(2100),
                "https://etcd 0:2379",
            ),
        ) { text ->
            Endpoint.parseOrNull(text).shouldBeNull()
            val failure = shouldThrow<IllegalArgumentException> { Endpoint.parse(text) }
            failure.message.orEmpty() shouldNotContain "etcd 0"
        }
    }

    test("an empty text is not an endpoint") {
        Endpoint.parseOrNull("").shouldBeNull()
    }

    test("hostile text never parses to an endpoint that differs from its canonical form") {
        checkAll(Arb.string(0..64)) { text ->
            val parsed = Endpoint.parseOrNull(text)
            parsed?.let { endpoint -> Endpoint.parse(endpoint.toString()) shouldBe endpoint }
        }
    }

    test("an endpoint is built from its parts and compared by value") {
        val built = Endpoint.of(EndpointScheme.HTTP, "::1", Port(2380))
        built.isIpv6 shouldBe true
        built.isSecure shouldBe false
        built.authority shouldBe "[::1]:2380"
        built shouldBe Endpoint.parse("http://[::1]:2380")
        built.hashCode() shouldBe Endpoint.parse("http://[::1]:2380").hashCode()
        built shouldNotBe Endpoint.of(EndpointScheme.HTTPS, "::1", Port(2380))
        built.equals("text") shouldBe false
        Endpoint.of(EndpointScheme.HTTPS, "etcd").port shouldBe Endpoint.DEFAULT_PORT
        shouldThrow<IllegalArgumentException> { Endpoint.of(EndpointScheme.HTTPS, "bad host") }
    }
})
