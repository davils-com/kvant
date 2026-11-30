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

package com.davils.kvant.core.txn

import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kvant.core.internal.request.CompareOperator
import com.davils.kvant.core.internal.request.CompareSpec
import com.davils.kvant.core.internal.request.CompareTarget
import com.davils.kvant.core.internal.request.RangeEnd
import kotlinx.io.bytestring.ByteString

/**
 * A comparison of the value of a key, completed by one of the infix functions, such as `value(key) eq expected`;
 * values are compared byte by byte.
 *
 * A comparison is not thread-safe and is used only inside the block of [ConditionsBuilder].
 *
 * @since 1.0.0
 */
@DavilsDsl
public class ValueComparison internal constructor(
    private val key: ByteString,
    private val record: (CompareSpec) -> Unit,
) {
    private var end: RangeEnd = RangeEnd.Single

    /**
     * Compares every key that starts with the key instead of the key alone; every key must pass.
     *
     * @return this comparison.
     * @since 1.0.0
     */
    public fun prefix(): ValueComparison {
        end = RangeEnd.Prefix
        return this
    }

    /**
     * Passes when the value equals [value].
     *
     * @param value the bytes to compare with.
     * @since 1.0.0
     */
    public infix fun eq(value: ByteString) {
        complete(CompareOperator.EQUAL, value)
    }

    /**
     * Passes when the value differs from [value].
     *
     * @param value the bytes to compare with.
     * @since 1.0.0
     */
    public infix fun ne(value: ByteString) {
        complete(CompareOperator.NOT_EQUAL, value)
    }

    /**
     * Passes when the value is greater than [value], byte by byte.
     *
     * @param value the bytes to compare with.
     * @since 1.0.0
     */
    public infix fun gt(value: ByteString) {
        complete(CompareOperator.GREATER, value)
    }

    /**
     * Passes when the value is less than [value], byte by byte.
     *
     * @param value the bytes to compare with.
     * @since 1.0.0
     */
    public infix fun lt(value: ByteString) {
        complete(CompareOperator.LESS, value)
    }

    private fun complete(operator: CompareOperator, value: ByteString) {
        record(
            CompareSpec(
                key = key,
                end = end,
                target = CompareTarget.VALUE,
                operator = operator,
                number = 0L,
                bytes = value,
            ),
        )
    }
}
