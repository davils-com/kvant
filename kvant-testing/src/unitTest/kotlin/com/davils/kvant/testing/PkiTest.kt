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

import com.davils.krypt.asn1.DerInteger
import com.davils.krypt.authority.store.Revocation
import com.davils.kvant.testing.internal.MemoryRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlin.time.Clock

class PkiTest : FunSpec({
    test("the test authority issues certificates for servers and clients that chain to its anchor") {
        val pki = testPki()
        val server = pki.server("localhost", "127.0.0.1")
        val client = pki.client("app")
        server.chain.last() shouldBe client.chain.last()
        client.certificate.toString() shouldContain "app"
    }

    test("the repository of the test authority keeps certificates and revocations") {
        val certificate = testPki().server("localhost").certificate
        val repository = MemoryRepository()
        repository.record(certificate) shouldBe true
        repository.record(certificate) shouldBe false
        repository.find(certificate.serialNumber) shouldBe certificate
        repository.find(DerInteger.of(1L)) shouldBe null
        val revocation = Revocation(serialNumber = certificate.serialNumber, revokedAt = Clock.System.now())
        repository.revoke(revocation) shouldBe true
        repository.revoke(revocation) shouldBe false
        repository.revocation(certificate.serialNumber) shouldBe revocation
        repository.revocations() shouldContainExactly listOf(revocation)
        repository.nextCrlNumber() shouldBe 1L
        repository.nextCrlNumber() shouldBe 2L
    }
})
