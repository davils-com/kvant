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

package com.davils.kvant.core.txn

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList
import com.davils.kvant.core.kv.ResponseHeader

/**
 * The answer to a transaction.
 *
 * A result is immutable and safe to share between threads.
 *
 * @property header the header of the answer; its revision is the revision of the transaction.
 * @property isSucceeded whether every condition passed, so the operations of `then` ran.
 * @since 1.0.0
 */
public class TxnResult internal constructor(
    public val header: ResponseHeader,
    public val isSucceeded: Boolean,
    resultsValues: List<OperationResult>,
) {
    /**
     * The results of the operations that ran, in their order.
     *
     * @since 1.0.0
     */
    public val results: List<OperationResult> = resultsValues.immutableList()

    /**
     * Compares every property.
     *
     * @param other the object to compare with.
     * @return `true` if [other] has the same properties.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is TxnResult &&
        other.header == header &&
        other.isSucceeded == isSucceeded &&
        other.results == results

    /**
     * Combines every property.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        var result = header.hashCode()
        result = result * PRIME + isSucceeded.hashCode()
        result = result * PRIME + results.hashCode()
        return result
    }

    /**
     * Shows the properties; bytes only by their size.
     *
     * @return the value as text.
     * @since 1.0.0
     */
    override fun toString(): String =
        "TxnResult(header=$header, isSucceeded=$isSucceeded, results=<${results.size} items>)"

    private companion object {
        const val PRIME: Int = 31
    }
}
