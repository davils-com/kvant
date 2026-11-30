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
import com.davils.kore.core.failure.contained
import com.davils.kvant.core.protocol.fixture.OtherMessage
import com.davils.kvant.core.protocol.fixture.SampleMessage
import com.davils.kvant.core.protocol.fixture.sampleMessages
import com.davils.kvant.core.protocol.schema.CompareMessage
import com.davils.kvant.core.protocol.schema.RequestOpMessage
import com.davils.kvant.core.protocol.schema.TxnRequestMessage
import com.davils.kvant.core.protocol.schema.WatchProgressRequestMessage
import com.davils.kvant.core.protocol.schema.WatchRequestMessage
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.kotest.property.Arb
import io.kotest.property.arbitrary.byte
import io.kotest.property.arbitrary.byteArray
import io.kotest.property.arbitrary.int
import io.kotest.property.checkAll
import kotlinx.io.bytestring.ByteString

private const val NEGATIVE: Long = -5L
private const val FUZZ_LENGTH: Int = 96
private const val SMALL_LIMIT: Int = 4
private const val DEPTH_LIMIT: Int = 2
private const val FIELD_LIMIT: Int = 3

private const val OUT_OF_RANGE: String = "out of the range"

private val codec: MessageCodec = MessageCodec()

private fun bytesOf(vararg values: Int): ByteArray = ByteArray(values.size) { index -> values[index].toByte() }

private fun decodeSample(vararg values: Int): Message = codec.decode(SampleMessage, bytesOf(*values))

private fun rejects(vararg values: Int): MalformedMessageException =
    shouldThrow<MalformedMessageException> { decodeSample(*values) }

class MessageCodecTest : FunSpec({
    context("a round trip") {
        test("reads back every message it wrote") {
            checkAll(sampleMessages()) { written ->
                codec.decode(SampleMessage, codec.encode(written)) shouldBe written
            }
        }

        test("writes a member of a oneof with its default value") {
            val chosen = message(SampleMessage) { set(SampleMessage.LEFT, 0L) }
            val bytes = codec.encode(chosen)
            bytes.toList() shouldBe bytesOf(0x70, 0x00).toList()
            codec.decode(SampleMessage, bytes).oneOf("side") shouldBe SampleMessage.LEFT
        }

        test("writes an empty message in a oneof") {
            val progress = message(WatchRequestMessage) {
                set(WatchRequestMessage.PROGRESS_REQUEST, message(WatchProgressRequestMessage))
            }
            val decoded = codec.decode(WatchRequestMessage, codec.encode(progress))
            decoded.oneOf("request_union") shouldBe WatchRequestMessage.PROGRESS_REQUEST
        }

        test("writes a negative int64 in ten bytes") {
            val negative = message(SampleMessage) { set(SampleMessage.SIGNED, NEGATIVE) }
            val bytes = codec.encode(negative)
            bytes.size shouldBe 1 + 10
            codec.decode(SampleMessage, bytes).long(SampleMessage.SIGNED) shouldBe NEGATIVE
        }

        test("nests transactions in transactions") {
            val inner = message(TxnRequestMessage) {
                addMessages(
                    TxnRequestMessage.COMPARE,
                    listOf(message(CompareMessage) { set(CompareMessage.VERSION, 0L) }),
                )
            }
            val outer = message(TxnRequestMessage) {
                addMessages(
                    TxnRequestMessage.SUCCESS,
                    listOf(message(RequestOpMessage) { set(RequestOpMessage.REQUEST_TXN, inner) }),
                )
            }
            codec.decode(TxnRequestMessage, codec.encode(outer)) shouldBe outer
        }

        test("reads the unpacked scalars of a repeated field") {
            decodeSample(0x50, 0x02, 0x50, 0x03).longs(SampleMessage.NUMBERS) shouldBe listOf(2L, 3L)
        }

        test("keeps no explicit default outside of a oneof") {
            decodeSample(0x08, 0x00).has(SampleMessage.SIGNED) shouldBe false
        }
    }

    context("unknown fields") {
        test("of every wire type are skipped") {
            val varint = intArrayOf(0xF8, 0x01, 0x05)
            val fixed64 = intArrayOf(0xF9, 0x01, 1, 2, 3, 4, 5, 6, 7, 8)
            val length = intArrayOf(0xFA, 0x01, 1, 9)
            val fixed32 = intArrayOf(0xFD, 0x01, 1, 2, 3, 4)
            val all = varint + fixed64 + length + fixed32
            val decoded = codec.decode(SampleMessage, ByteArray(all.size) { index -> all[index].toByte() })
            decoded shouldBe message(SampleMessage)
        }

        test("of a group are refused") {
            rejects(0xFB, 0x01).message shouldContain "unsupported wire type"
        }
    }

    context("hostile bytes") {
        test("never escape as anything but a malformed message") {
            checkAll(Arb.byteArray(Arb.int(0..FUZZ_LENGTH), Arb.byte())) { bytes ->
                val outcome = contained { codec.decode(SampleMessage, bytes) }
                val failure = outcome.exceptionOrNull()
                (failure == null || failure is MalformedMessageException) shouldBe true
            }
        }

        test("with a field number of zero are refused") {
            rejects(0x00, 0x00).message shouldContain "field number"
        }

        test("with a varint of eleven bytes are refused") {
            rejects(0x08, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0x01).message shouldContain
                "too long"
        }

        test("with a tenth varint byte above one are refused") {
            rejects(0x08, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0x02).message shouldContain
                "not canonical"
        }

        test("with an overlong varint are refused") {
            rejects(0x08, 0x81, 0x00).message shouldContain "not canonical"
        }

        test("that end early are refused") {
            rejects(0x08).message shouldContain "ends early"
        }

        test("with a length beyond the message are refused") {
            rejects(0x3A, 0x05, 0x01).message shouldContain "length exceeds"
        }

        test("with a negative length are refused") {
            rejects(0x3A, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0xFF, 0x01)
        }

        test("with an empty packed list hold no value") {
            val decoded = codec.decode(SampleMessage, byteArrayOf(0x52, 0x00))
            decoded.has(SampleMessage.NUMBERS) shouldBe false
            decoded shouldBe message(SampleMessage)
        }

        test("with a fixed value beyond the message are refused") {
            rejects(0xF9, 0x01, 0x01).message shouldContain "exceeds its message"
        }

        test("with a singular field twice are refused") {
            rejects(0x08, 0x01, 0x08, 0x02).message shouldContain "repeats"
        }

        test("with two members of a oneof are refused") {
            rejects(0x70, 0x01, 0x7A, 0x00).message shouldContain "oneof"
        }

        test("with the wrong wire type are refused") {
            rejects(0x0A, 0x00).message shouldContain "wrong wire type"
        }

        test("with an int32 out of range are refused") {
            rejects(0x18, 0x80, 0x80, 0x80, 0x80, 0x10).message shouldContain OUT_OF_RANGE
        }

        test("with a uint32 out of range are refused") {
            rejects(0x20, 0x80, 0x80, 0x80, 0x80, 0x10).message shouldContain OUT_OF_RANGE
        }

        test("with a boolean of two are refused") {
            rejects(0x30, 0x02).message shouldContain OUT_OF_RANGE
        }

        test("with invalid UTF-8 are refused") {
            rejects(0x42, 0x01, 0xFF).message shouldContain "UTF-8"
        }
    }

    context("the limits") {
        test("refuse a message larger than the maximum when reading") {
            val small = MessageCodec(CodecLimits(maxMessageBytes = SMALL_LIMIT))
            shouldThrow<MalformedMessageException> { small.decode(SampleMessage, ByteArray(SMALL_LIMIT + 1)) }
        }

        test("refuse a message larger than the maximum when writing") {
            val small = MessageCodec(CodecLimits(maxMessageBytes = SMALL_LIMIT))
            val large = message(SampleMessage) { set(SampleMessage.TEXT, "x".repeat(SMALL_LIMIT)) }
            shouldThrow<MalformedMessageException> { small.encode(large) }
        }

        test("refuse messages that nest too deep") {
            val shallow = MessageCodec(CodecLimits(maxDepth = DEPTH_LIMIT))
            val deep = message(SampleMessage) {
                set(SampleMessage.CHILD, message(SampleMessage) { set(SampleMessage.CHILD, message(SampleMessage)) })
            }
            shouldThrow<MalformedMessageException> { shallow.encode(deep) }
            shouldThrow<MalformedMessageException> { shallow.decode(SampleMessage, codec.encode(deep)) }
        }

        test("refuse a message with too many values") {
            val few = MessageCodec(CodecLimits(maxFields = FIELD_LIMIT))
            val many = message(SampleMessage) { addLongs(SampleMessage.NUMBERS, listOf(1L, 2L, 3L)) }
            shouldThrow<MalformedMessageException> { few.decode(SampleMessage, codec.encode(many)) }
        }

        test("charge a nested message more than a value") {
            val few = MessageCodec(CodecLimits(maxFields = 10))
            val children = message(SampleMessage) {
                addMessages(SampleMessage.CHILDREN, List(3) { message(SampleMessage) })
            }
            shouldThrow<MalformedMessageException> { few.decode(SampleMessage, codec.encode(children)) }
            val one = message(SampleMessage) { addMessages(SampleMessage.CHILDREN, listOf(message(SampleMessage))) }
            few.decode(SampleMessage, codec.encode(one)) shouldBe one
        }

        test("are shown by the codec") {
            codec.toString() shouldContain "maxDepth=${CodecLimits.DEFAULT_MAX_DEPTH}"
        }

        test("refuse bounds out of range") {
            shouldThrow<IllegalArgumentException> { CodecLimits(maxMessageBytes = 0) }
            shouldThrow<IllegalArgumentException> { CodecLimits(maxDepth = CodecLimits.HARD_MAX_DEPTH + 1) }
            shouldThrow<IllegalArgumentException> { CodecLimits(maxFields = 0) }
        }
    }

    test("strings and bytes never appear in the text of a message") {
        val secret = message(SampleMessage) {
            set(SampleMessage.TEXT, "password")
            set(SampleMessage.DATA, ByteString("key".encodeToByteArray()))
            set(SampleMessage.NESTED_CHOICE, message(OtherMessage) { set(OtherMessage.NAME, "hidden") })
        }
        val shown = secret.toString()
        shown shouldNotContain "password"
        shown shouldNotContain "key"
        shown shouldNotContain "hidden"
        shown shouldContain "<8 chars>"
    }
})
