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

package com.davils.kvant.core.protocol

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.protocol.fixture.DoubledSchema
import com.davils.kvant.core.protocol.fixture.OtherMessage
import com.davils.kvant.core.protocol.fixture.SampleMessage
import com.davils.kvant.core.protocol.fixture.TargetedSchema
import com.davils.kvant.core.protocol.schema.KvService
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import kotlinx.io.bytestring.ByteString

private const val VALUE: Long = 7L
private const val UINT32_MAXIMUM: Long = 0xFFFF_FFFFL

private val chunk: ByteString = ByteString(byteArrayOf(1, 2))

class MessageTest : FunSpec({
    context("a field that is not set") {
        val empty = message(SampleMessage)

        test("reads as its default") {
            empty.long(SampleMessage.SIGNED) shouldBe 0L
            empty.bool(SampleMessage.FLAG) shouldBe false
            empty.bytes(SampleMessage.DATA).size shouldBe 0
            empty.string(SampleMessage.TEXT) shouldBe ""
            empty.child(SampleMessage.CHILD) shouldBe null
            empty.longs(SampleMessage.NUMBERS) shouldBe emptyList()
            empty.byteStrings(SampleMessage.CHUNKS) shouldBe emptyList()
            empty.strings(SampleMessage.WORDS) shouldBe emptyList()
            empty.messages(SampleMessage.CHILDREN) shouldBe emptyList()
            empty.oneOf("side") shouldBe null
            empty.has(SampleMessage.SIGNED) shouldBe false
        }

        test("is not shown") {
            empty.toString() shouldBe "test.Sample()"
        }
    }

    context("a field that is set") {
        val full = message(SampleMessage) {
            set(SampleMessage.SIGNED, VALUE)
            set(SampleMessage.FLAG, true)
            set(SampleMessage.DATA, chunk)
            set(SampleMessage.TEXT, "text")
            set(SampleMessage.CHILD, message(SampleMessage))
            addLongs(SampleMessage.NUMBERS, listOf(VALUE))
            addBytes(SampleMessage.CHUNKS, listOf(chunk))
            addStrings(SampleMessage.WORDS, listOf("word"))
            addMessages(SampleMessage.CHILDREN, listOf(message(SampleMessage)))
            set(SampleMessage.RIGHT, chunk)
        }

        test("reads back its value") {
            full.long(SampleMessage.SIGNED) shouldBe VALUE
            full.bool(SampleMessage.FLAG) shouldBe true
            full.bytes(SampleMessage.DATA) shouldBe chunk
            full.string(SampleMessage.TEXT) shouldBe "text"
            full.child(SampleMessage.CHILD) shouldBe message(SampleMessage)
            full.longs(SampleMessage.NUMBERS) shouldBe listOf(VALUE)
            full.byteStrings(SampleMessage.CHUNKS) shouldBe listOf(chunk)
            full.strings(SampleMessage.WORDS) shouldBe listOf("word")
            full.messages(SampleMessage.CHILDREN).size shouldBe 1
            full.oneOf("side") shouldBe SampleMessage.RIGHT
        }

        test("is shown with sizes only") {
            full.toString() shouldContain "signed=7"
            full.toString() shouldContain "data=<2 bytes>"
            full.toString() shouldContain "numbers=<1 values>"
        }

        test("keeps its lists immutable") {
            val numbers = full.longs(SampleMessage.NUMBERS)
            shouldThrow<UnsupportedOperationException> { (numbers as MutableList<Long>).add(VALUE) }
        }

        test("makes equal messages equal") {
            val same = message(SampleMessage) { set(SampleMessage.SIGNED, VALUE) }
            val twin = message(SampleMessage) { set(SampleMessage.SIGNED, VALUE) }
            same shouldBe twin
            same.hashCode() shouldBe twin.hashCode()
            same shouldNotBe full
            same shouldNotBe message(OtherMessage)
            same.equals("text") shouldBe false
        }
    }

    context("the builder") {
        test("replaces the other members of a oneof") {
            val chosen = message(SampleMessage) {
                set(SampleMessage.LEFT, VALUE)
                set(SampleMessage.NESTED_CHOICE, message(OtherMessage))
            }
            chosen.oneOf("side") shouldBe SampleMessage.NESTED_CHOICE
            chosen.has(SampleMessage.LEFT) shouldBe false
        }

        test("clears a field set to its default") {
            val cleared = message(SampleMessage) {
                set(SampleMessage.SIGNED, VALUE)
                set(SampleMessage.SIGNED, 0)
                set(SampleMessage.FLAG, false)
                set(SampleMessage.TEXT, "")
                addLongs(SampleMessage.NUMBERS, emptyList())
            }
            cleared shouldBe message(SampleMessage)
        }

        test("appends to a repeated field") {
            val appended = message(SampleMessage) {
                addLongs(SampleMessage.NUMBERS, listOf(1L))
                addLongs(SampleMessage.NUMBERS, listOf(2L))
            }
            appended.longs(SampleMessage.NUMBERS) shouldBe listOf(1L, 2L)
        }

        test("accepts the bounds of the 32-bit kinds") {
            val bounds = message(SampleMessage) {
                set(SampleMessage.SMALL, Int.MIN_VALUE)
                set(SampleMessage.SMALL_UNSIGNED, UINT32_MAXIMUM)
                set(SampleMessage.CHOICE, Int.MAX_VALUE)
            }
            bounds.long(SampleMessage.SMALL_UNSIGNED) shouldBe UINT32_MAXIMUM
        }

        test("refuses a value out of the range of its field") {
            shouldThrow<IllegalArgumentException> {
                message(
                    SampleMessage,
                ) { set(SampleMessage.SMALL, Long.MAX_VALUE) }
            }
            shouldThrow<IllegalArgumentException> { message(SampleMessage) { set(SampleMessage.SMALL_UNSIGNED, -1L) } }
            shouldThrow<IllegalArgumentException> {
                message(
                    SampleMessage,
                ) { set(SampleMessage.CHOICE, Long.MIN_VALUE) }
            }
        }

        test("refuses a field of another kind") {
            shouldThrow<IllegalArgumentException> { message(SampleMessage) { set(SampleMessage.SIGNED, "text") } }
            shouldThrow<IllegalArgumentException> { message(SampleMessage) { set(SampleMessage.FLAG, VALUE) } }
            shouldThrow<IllegalArgumentException> { message(SampleMessage) { set(SampleMessage.NUMBERS, VALUE) } }
            shouldThrow<IllegalArgumentException> {
                message(
                    SampleMessage,
                ) { addLongs(SampleMessage.SIGNED, listOf(1L)) }
            }
        }

        test("refuses a field of another schema") {
            shouldThrow<IllegalArgumentException> { message(SampleMessage) { set(OtherMessage.NAME, "name") } }
            shouldThrow<IllegalArgumentException> { message(SampleMessage).string(OtherMessage.NAME) }
        }

        test("refuses a message of another schema") {
            shouldThrow<IllegalArgumentException> {
                message(
                    SampleMessage,
                ) { set(SampleMessage.CHILD, message(OtherMessage)) }
            }
            shouldThrow<IllegalArgumentException> {
                message(SampleMessage) { addMessages(SampleMessage.CHILDREN, listOf(message(OtherMessage))) }
            }
        }

        test("refuses to read a field as another kind") {
            shouldThrow<IllegalArgumentException> { message(SampleMessage).bool(SampleMessage.SIGNED) }
            shouldThrow<IllegalArgumentException> { message(SampleMessage).longs(SampleMessage.SIGNED) }
        }
    }

    context("a schema") {
        test("finds its fields by number") {
            SampleMessage.fieldOrNull(1) shouldBe SampleMessage.SIGNED
            SampleMessage.fieldOrNull(Int.MAX_VALUE) shouldBe null
            SampleMessage.fields.first() shouldBe SampleMessage.SIGNED
        }

        test("is shown by its name and its fields with their numbers") {
            SampleMessage.toString() shouldBe "test.Sample"
            SampleMessage.SIGNED.toString() shouldBe "test.Sample.signed(1)"
        }

        test("knows the schema of a message field only") {
            SampleMessage.CHILD.messageSchema shouldBe SampleMessage
            shouldThrow<IllegalStateException> { SampleMessage.SIGNED.messageSchema }
        }

        test("refuses a number declared twice and a target on a scalar") {
            shouldThrow<IllegalArgumentException> { DoubledSchema() }
            shouldThrow<IllegalArgumentException> { TargetedSchema() }
        }
    }

    test("an rpc is named after its service and method") {
        val rpc = KvService.RANGE
        rpc.fullName shouldBe "etcdserverpb.KV/Range"
        rpc.toString() shouldBe rpc.fullName
        rpc.kind shouldBe RpcKind.UNARY
    }
})
