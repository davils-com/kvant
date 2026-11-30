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
import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.Limits
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.internal.request.TxnSpec

/**
 * A transaction: when every condition of [whenever] passes, the operations of [then] run, otherwise those of
 * [otherwise], all atomically at one revision.
 *
 * Such as:
 * ```
 * kv.txn {
 *     whenever { createRevision(key) eq 0L }
 *     then { put(key, value) }
 *     otherwise { get(key) }
 * }
 * ```
 *
 * A transaction that nests deeper than [Limits.MAX_TRANSACTION_DEPTH] or whose branches or conditions hold more
 * operations than the limit of the client is refused with [ClientViolationCodes.TRANSACTION_TOO_LARGE] before
 * anything is sent. A builder is not thread-safe and is used only inside its block.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class TxnBuilder internal constructor(private val depth: Int = 1) {
    private val conditions = ConditionsBuilder()
    private val success = OperationsBuilder(depth)
    private val failure = OperationsBuilder(depth)

    init {
        if (depth > Limits.MAX_TRANSACTION_DEPTH) {
            throw EtcdException(EtcdFailure.Refused(ClientViolationCodes.TRANSACTION_TOO_LARGE))
        }
    }

    /**
     * Adds the conditions of the transaction.
     *
     * @param block the conditions.
     * @since 1.0.0
     */
    public fun whenever(block: ConditionsBuilder.() -> Unit) {
        conditions.block()
    }

    /**
     * Adds the operations that run when every condition passes.
     *
     * @param block the operations.
     * @since 1.0.0
     */
    public fun then(block: OperationsBuilder.() -> Unit) {
        success.block()
    }

    /**
     * Adds the operations that run when a condition fails.
     *
     * @param block the operations.
     * @since 1.0.0
     */
    public fun otherwise(block: OperationsBuilder.() -> Unit) {
        failure.block()
    }

    internal fun build(): TxnSpec = TxnSpec(
        conditions = conditions.conditions.toList(),
        success = success.operations.toList(),
        failure = failure.operations.toList(),
    )
}
