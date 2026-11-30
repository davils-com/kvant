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

package com.davils.kvant.core.internal.request

import kotlinx.io.bytestring.ByteString

private const val LAST_BYTE: Int = 0xFF
private val ZERO: ByteString = ByteString(byteArrayOf(0))
private val EMPTY: ByteString = ByteString()

internal class KeySpace(val prefix: ByteString) {
    val isRoot: Boolean get() = prefix.size == 0

    fun key(key: ByteString): ByteString = concat(first = prefix, second = key)

    fun rangeEnd(key: ByteString, end: RangeEnd): ByteString = when (end) {
        RangeEnd.Single -> EMPTY
        RangeEnd.Prefix -> prefixEnd(concat(first = prefix, second = key))
        RangeEnd.FromKey -> prefixEnd(prefix)
        is RangeEnd.Explicit -> explicitEnd(end.end)
    }

    fun strip(key: ByteString): ByteString? {
        if (isRoot) return key
        val isInside = key.size >= prefix.size && key.substring(startIndex = 0, endIndex = prefix.size) == prefix
        return key.takeIf { isInside }?.substring(prefix.size)
    }

    fun nested(inner: ByteString): KeySpace = KeySpace(concat(first = prefix, second = inner))

    private fun explicitEnd(end: ByteString): ByteString {
        if (end == ZERO) return prefixEnd(prefix)
        return concat(first = prefix, second = end)
    }

    companion object {
        val ROOT: KeySpace = KeySpace(EMPTY)

        fun prefixEnd(key: ByteString): ByteString {
            val bytes = key.toByteArray()
            val last = bytes.indexOfLast { byte -> byte.toInt() and LAST_BYTE != LAST_BYTE }
            if (last < 0) return ZERO
            val end = bytes.copyOf(last + 1)
            end[last] = (end[last] + 1).toByte()
            return ByteString(end)
        }

        fun concat(first: ByteString, second: ByteString): ByteString {
            if (first.size == 0) return second
            return ByteString(first.toByteArray() + second.toByteArray())
        }
    }
}
