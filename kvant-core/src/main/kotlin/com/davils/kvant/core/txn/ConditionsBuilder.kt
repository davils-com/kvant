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
import com.davils.kvant.core.internal.request.CompareSpec
import com.davils.kvant.core.internal.request.CompareTarget
import kotlinx.io.bytestring.ByteString

/**
 * The conditions of a transaction, used by [TxnBuilder.whenever]; the transaction succeeds when every condition
 * passes.
 *
 * A key that does not exist has the version, the revisions and the lease `0` and an empty value, so
 * `createRevision(key) eq 0L` tests that a key is absent. A builder is not thread-safe and is used only inside its
 * block.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class ConditionsBuilder internal constructor() {
    internal val conditions: MutableList<CompareSpec> = mutableListOf()

    /**
     * Compares how often the key changed since its creation.
     *
     * @param key the key.
     * @return the comparison to complete.
     * @since 1.0.0
     */
    public fun version(key: ByteString): NumericComparison = numeric(key, CompareTarget.VERSION)

    /**
     * Compares the revision of the creation of the key.
     *
     * @param key the key.
     * @return the comparison to complete.
     * @since 1.0.0
     */
    public fun createRevision(key: ByteString): NumericComparison = numeric(key, CompareTarget.CREATE)

    /**
     * Compares the revision of the last change of the key.
     *
     * @param key the key.
     * @return the comparison to complete.
     * @since 1.0.0
     */
    public fun modRevision(key: ByteString): NumericComparison = numeric(key, CompareTarget.MOD)

    /**
     * Compares the ID of the lease the key is attached to.
     *
     * @param key the key.
     * @return the comparison to complete.
     * @since 1.0.0
     */
    public fun lease(key: ByteString): NumericComparison = numeric(key, CompareTarget.LEASE)

    /**
     * Compares the value of the key.
     *
     * @param key the key.
     * @return the comparison to complete.
     * @since 1.0.0
     */
    public fun value(key: ByteString): ValueComparison = ValueComparison(key) { spec -> conditions += spec }

    private fun numeric(key: ByteString, target: CompareTarget): NumericComparison =
        NumericComparison(key, target) { spec -> conditions += spec }
}
