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

private const val SEVEN_BITS: Int = 0x7F
private const val CONTINUATION: Int = 0x80
private const val BYTE_MASK: Int = 0xFF
private const val MAXIMUM_VARINT_BYTES: Int = 10
private const val LAST_VARINT_BYTE_MAXIMUM: Int = 1
private const val SEVEN: Int = 7
private const val TAG_SHIFT: Int = 3
private const val WIRE_MASK: Long = 7L
private const val BYTES_PER_LONG: Int = 8
private const val BYTES_PER_INT: Int = 4
private const val MAXIMUM_FIELD_NUMBER: Long = 536_870_911L
private val FIXED_SIZES: Map<Int, Int> = mapOf(WireType.FIXED64 to BYTES_PER_LONG, WireType.FIXED32 to BYTES_PER_INT)

internal class ProtoReader(
    private val bytes: ByteArray,
    private var position: Int,
    private val limit: Int,
) {
    val hasMore: Boolean get() = position < limit

    var field: Int = 0
        private set

    var wireType: Int = 0
        private set

    fun next() {
        val tag = varint()
        val number = tag ushr TAG_SHIFT
        if (number <= 0L || number > MAXIMUM_FIELD_NUMBER) throw MalformedMessageException("a field number is invalid")
        field = number.toInt()
        wireType = (tag and WIRE_MASK).toInt()
    }

    fun varint(): Long {
        var result = 0L
        var index = 0
        var next: Int
        do {
            if (index == MAXIMUM_VARINT_BYTES) throw MalformedMessageException("a varint is too long")
            next = nextByte()
            result = result or ((next and SEVEN_BITS).toLong() shl index * SEVEN)
            index += 1
        } while (next and CONTINUATION != 0)
        val isPadded = index > 1 && next == 0
        val isOverflowing = index == MAXIMUM_VARINT_BYTES && next > LAST_VARINT_BYTE_MAXIMUM
        if (isPadded || isOverflowing) throw MalformedMessageException("a varint is not canonical")
        return result
    }

    fun window(): ProtoReader {
        val length = varint()
        if (length < 0L || length > (limit - position).toLong()) {
            throw MalformedMessageException("a length exceeds its message")
        }
        val from = position
        position += length.toInt()
        return ProtoReader(bytes = bytes, position = from, limit = position)
    }

    fun remaining(): ByteArray {
        val copy = bytes.copyOfRange(fromIndex = position, toIndex = limit)
        position = limit
        return copy
    }

    fun skip() {
        val fixed = FIXED_SIZES[wireType]
        if (fixed != null) return advance(fixed)
        if (wireType == WireType.VARINT) {
            varint()
            return
        }
        if (wireType != WireType.LENGTH) throw MalformedMessageException("field $field has an unsupported wire type")
        window()
    }

    private fun advance(count: Int) {
        if (count > limit - position) throw MalformedMessageException("a value exceeds its message")
        position += count
    }

    private fun nextByte(): Int {
        if (position >= limit) throw MalformedMessageException("the message ends early")
        val value = bytes[position].toInt() and BYTE_MASK
        position += 1
        return value
    }

    companion object {
        fun of(bytes: ByteArray): ProtoReader = ProtoReader(bytes = bytes, position = 0, limit = bytes.size)
    }
}
