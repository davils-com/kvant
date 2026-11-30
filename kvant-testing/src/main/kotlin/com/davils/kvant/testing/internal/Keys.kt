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

package com.davils.kvant.testing.internal

import kotlinx.io.bytestring.ByteString

private const val BYTE_MASK: Int = 0xFF
private val ALL_KEYS: ByteString = ByteString(byteArrayOf(0))

internal object Keys {
    val ORDER: Comparator<ByteString> = Comparator { left, right -> compare(left, right) }

    fun compare(left: ByteString, right: ByteString): Int {
        val shared = minOf(a = left.size, b = right.size)
        val difference = (0 until shared).firstOrNull { index -> left[index] != right[index] }
        if (difference == null) return left.size.compareTo(right.size)
        return (left[difference].toInt() and BYTE_MASK).compareTo(right[difference].toInt() and BYTE_MASK)
    }

    fun inRange(key: ByteString, start: ByteString, end: ByteString): Boolean {
        if (end.size == 0) return key == start
        val isAfterStart = compare(left = key, right = start) >= 0
        return isAfterStart && (end == ALL_KEYS || compare(left = key, right = end) < 0)
    }
}
