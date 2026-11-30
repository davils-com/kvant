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

package com.davils.kvant.core.protocol.internal

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.protocol.MalformedMessageException

private const val INITIAL_CAPACITY: Int = 64
private const val SEVEN_BITS: Long = 0x7FL
private const val CONTINUATION: Int = 0x80
private const val SEVEN: Int = 7
private const val TAG_SHIFT: Int = 3

internal class ProtoWriter(private val limit: Int) {
    private var bytes: ByteArray = ByteArray(INITIAL_CAPACITY)

    var size: Int = 0
        private set

    fun tag(field: Int, wireType: Int) {
        varint(field.toLong() shl TAG_SHIFT or wireType.toLong())
    }

    fun varint(value: Long) {
        var remaining = value
        while (remaining and SEVEN_BITS.inv() != 0L) {
            byte(((remaining and SEVEN_BITS).toInt() or CONTINUATION).toByte())
            remaining = remaining ushr SEVEN
        }
        byte(remaining.toByte())
    }

    fun lengthDelimited(field: Int, value: ByteArray) {
        tag(field, WireType.LENGTH)
        varint(value.size.toLong())
        raw(value)
    }

    fun raw(value: ByteArray) {
        ensure(value.size)
        value.copyInto(bytes, destinationOffset = size)
        size += value.size
    }

    fun toByteArray(): ByteArray = bytes.copyOf(size)

    private fun byte(value: Byte) {
        ensure(1)
        bytes[size] = value
        size += 1
    }

    private fun ensure(extra: Int) {
        val needed = size.toLong() + extra
        if (needed > limit) throw MalformedMessageException("the message is too large")
        if (needed <= bytes.size) return
        val grown = minOf(a = maxOf(a = needed, b = bytes.size * 2L), b = limit.toLong())
        bytes = bytes.copyOf(grown.toInt())
    }
}
