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

package com.davils.kvant.core.protocol.fixture

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.message
import io.kotest.property.Arb
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.byte
import io.kotest.property.arbitrary.byteArray
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.string
import kotlinx.io.bytestring.ByteString

private const val MAXIMUM_LIST: Int = 4
private const val MAXIMUM_BYTES: Int = 16
private const val UINT32_MAXIMUM: Long = 0xFFFF_FFFFL

val sampleBytes: Arb<ByteString> = Arb.byteArray(Arb.int(0..MAXIMUM_BYTES), Arb.byte()).map(::ByteString)

fun sampleMessages(depth: Int = 2): Arb<Message> = arbitrary {
    val longs = Arb.long()
    val words = Arb.string(0..MAXIMUM_BYTES)
    val signed = longs.bind()
    val unsigned = longs.bind()
    val small = Arb.int().bind()
    val smallUnsigned = Arb.long(0L..UINT32_MAXIMUM).bind()
    val choice = Arb.int(0..MAXIMUM_LIST).bind()
    val isFlag = Arb.boolean().bind()
    val data = sampleBytes.bind()
    val text = words.bind()
    val numbers = Arb.list(longs, 0..MAXIMUM_LIST).bind()
    val chunks = Arb.list(sampleBytes, 0..MAXIMUM_LIST).bind()
    val texts = Arb.list(words, 0..MAXIMUM_LIST).bind()
    val childCount = Arb.int(0..minOf(a = 2, b = maxOf(a = 0, b = depth))).bind()
    val children = (0 until childCount).map { sampleMessages(depth - 1).bind() }
    val hasLeft = Arb.boolean().bind()
    val left = longs.bind()
    message(SampleMessage) {
        set(SampleMessage.SIGNED, signed)
        set(SampleMessage.UNSIGNED, unsigned)
        set(SampleMessage.SMALL, small)
        set(SampleMessage.SMALL_UNSIGNED, smallUnsigned)
        set(SampleMessage.CHOICE, choice)
        set(SampleMessage.FLAG, isFlag)
        set(SampleMessage.DATA, data)
        set(SampleMessage.TEXT, text)
        addLongs(SampleMessage.NUMBERS, numbers)
        addBytes(SampleMessage.CHUNKS, chunks)
        addStrings(SampleMessage.WORDS, texts)
        children.firstOrNull()?.let { child -> set(SampleMessage.CHILD, child) }
        addMessages(SampleMessage.CHILDREN, children)
        if (hasLeft) set(SampleMessage.LEFT, left)
    }
}
