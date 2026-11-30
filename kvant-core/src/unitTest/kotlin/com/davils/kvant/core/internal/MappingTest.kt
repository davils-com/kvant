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

@file:OptIn(DavilsInternal::class)

package com.davils.kvant.core.internal

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.Limits
import com.davils.kvant.core.endpoint.internal.isHostName
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.internal.discovery.parseSrv
import com.davils.kvant.core.internal.discovery.recordsOf
import com.davils.kvant.core.internal.mapping.eventOf
import com.davils.kvant.core.internal.mapping.headerOf
import com.davils.kvant.core.internal.mapping.keyOf
import com.davils.kvant.core.internal.mapping.revisionOf
import com.davils.kvant.core.internal.mapping.txnResultOf
import com.davils.kvant.core.internal.request.KeySpace
import com.davils.kvant.core.internal.request.RangeEnd
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.EventMessage
import com.davils.kvant.core.protocol.schema.ResponseOpMessage
import com.davils.kvant.core.protocol.schema.TxnResponseMessage
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.io.bytestring.ByteString
import javax.naming.directory.BasicAttributes

private val SPACE: KeySpace = KeySpace("/app/".bytes)
private val ZERO: ByteString = ByteString(byteArrayOf(0))

private fun ByteArray.asKey(): ByteString = ByteString(this)

class MappingTest : FunSpec({
    context("a key space") {
        test("strips its prefix and refuses keys outside of it") {
            SPACE.strip("/app/k".bytes) shouldBe "k".bytes
            SPACE.strip("/ap".bytes) shouldBe null
            SPACE.strip("/other".bytes) shouldBe null
            KeySpace.ROOT.strip("/k".bytes) shouldBe "/k".bytes
            shouldThrow<EtcdException> { SPACE.keyOf("/other".bytes) }.failure shouldBe EtcdFailure.Malformed
        }

        test("ends a range after the last key of a prefix") {
            KeySpace.prefixEnd("a".bytes) shouldBe "b".bytes
            KeySpace.prefixEnd(byteArrayOf(0x61, -1).asKey()) shouldBe "b".bytes
            KeySpace.prefixEnd(byteArrayOf(-1, -1).asKey()) shouldBe ZERO
            KeySpace.prefixEnd(ByteString()) shouldBe ZERO
        }

        test("maps every kind of range end into the space") {
            SPACE.rangeEnd("k".bytes, RangeEnd.Single) shouldBe ByteString()
            SPACE.rangeEnd("k".bytes, RangeEnd.Prefix) shouldBe "/app/l".bytes
            SPACE.rangeEnd("k".bytes, RangeEnd.FromKey) shouldBe "/app0".bytes
            SPACE.rangeEnd("k".bytes, RangeEnd.Explicit(ZERO)) shouldBe "/app0".bytes
            SPACE.rangeEnd("k".bytes, RangeEnd.Explicit("z".bytes)) shouldBe "/app/z".bytes
        }
    }

    context("a response") {
        test("without a header has an empty one") {
            headerOf(null).revision shouldBe 0L
        }

        test("with an event of an unknown type or without a key is malformed") {
            val unknown = message(EventMessage) { set(EventMessage.TYPE, 7L) }
            shouldThrow<EtcdException> { SPACE.eventOf(unknown) }.failure shouldBe EtcdFailure.Malformed
            shouldThrow<EtcdException> { SPACE.eventOf(message(EventMessage)) }.failure shouldBe EtcdFailure.Malformed
        }

        test("with an operation of a transaction that holds no result is malformed") {
            val response = message(TxnResponseMessage) {
                addMessages(TxnResponseMessage.RESPONSES, listOf(message(ResponseOpMessage)))
            }
            shouldThrow<EtcdException> { SPACE.txnResultOf(response) }.failure shouldBe EtcdFailure.Malformed
        }
    }

    context("a revision") {
        test("that is negative or the largest number is malformed") {
            revisionOf(1L) shouldBe 1L
            shouldThrow<EtcdException> { revisionOf(-1L) }.failure shouldBe EtcdFailure.Malformed
            shouldThrow<EtcdException> { revisionOf(Long.MAX_VALUE) }.failure shouldBe EtcdFailure.Malformed
        }
    }

    context("a name") {
        test("of a host follows RFC 1123") {
            isHostName("etcd-0.example.com") shouldBe true
            isHostName("a".repeat(63)) shouldBe true
            isHostName("a".repeat(64)) shouldBe false
            isHostName("") shouldBe false
            isHostName("a.".repeat(127) + "a") shouldBe false
            isHostName("-a") shouldBe false
            isHostName("a-") shouldBe false
            isHostName("a_b") shouldBe false
            isHostName("a..b") shouldBe false
            isHostName("example.123") shouldBe false
        }

        test("that is shown must be sized and safe") {
            isShowableName("name", maximum = 4) shouldBe true
            isShowableName("", maximum = 4) shouldBe false
            isShowableName("names", maximum = 4) shouldBe false
            isShowableName("a\uD800", maximum = 4) shouldBe false
            isShowableName("a‮", maximum = 4) shouldBe false
        }

        test("of a token holds visible ASCII only") {
            isTokenCharacter('a') shouldBe true
            isTokenCharacter(' ') shouldBe false
            isTokenCharacter('\u007f') shouldBe false
        }

        test("of a token is sized") {
            isTokenSized(1) shouldBe true
            isTokenSized(0) shouldBe false
            isTokenSized(Limits.MAX_TOKEN_LENGTH + 1) shouldBe false
        }
    }

    context("an SRV answer") {
        test("lists its records and nothing without any") {
            recordsOf(BasicAttributes()).shouldBeEmpty()
            parseSrv("-1 0 2379 etcd.") shouldBe null
            recordsOf(BasicAttributes("SRV", "0 0 2379 etcd.")) shouldContainExactly listOf("0 0 2379 etcd.")
        }
    }
})
