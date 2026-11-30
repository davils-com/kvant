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

import com.davils.kvant.core.kv.DeleteResult
import com.davils.kvant.core.kv.GetResult
import com.davils.kvant.core.kv.PutResult

/**
 * The result of one operation of a transaction, of the kind of the operation.
 *
 * @since 1.0.0
 */
public sealed interface OperationResult {
    /**
     * The result of a read.
     *
     * @property result the keys that were read.
     * @since 1.0.0
     */
    public class Got internal constructor(public val result: GetResult) : OperationResult {
        /**
         * Compares the result.
         *
         * @param other the object to compare with.
         * @return `true` if [other] is the same result.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Got && other.result == result

        /**
         * Hashes the result.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = result.hashCode()

        /**
         * Shows the result.
         *
         * @return the result as text.
         * @since 1.0.0
         */
        override fun toString(): String = "Got($result)"
    }

    /**
     * The result of a write.
     *
     * @property result the answer to the write.
     * @since 1.0.0
     */
    public class Put internal constructor(public val result: PutResult) : OperationResult {
        /**
         * Compares the result.
         *
         * @param other the object to compare with.
         * @return `true` if [other] is the same result.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Put && other.result == result

        /**
         * Hashes the result.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = result.hashCode()

        /**
         * Shows the result.
         *
         * @return the result as text.
         * @since 1.0.0
         */
        override fun toString(): String = "Put($result)"
    }

    /**
     * The result of a deletion.
     *
     * @property result the answer to the deletion.
     * @since 1.0.0
     */
    public class Deleted internal constructor(public val result: DeleteResult) : OperationResult {
        /**
         * Compares the result.
         *
         * @param other the object to compare with.
         * @return `true` if [other] is the same result.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Deleted && other.result == result

        /**
         * Hashes the result.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = result.hashCode()

        /**
         * Shows the result.
         *
         * @return the result as text.
         * @since 1.0.0
         */
        override fun toString(): String = "Deleted($result)"
    }

    /**
     * The result of a nested transaction.
     *
     * @property result the answer to the nested transaction.
     * @since 1.0.0
     */
    public class Nested internal constructor(public val result: TxnResult) : OperationResult {
        /**
         * Compares the result.
         *
         * @param other the object to compare with.
         * @return `true` if [other] is the same result.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Nested && other.result == result

        /**
         * Hashes the result.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = result.hashCode()

        /**
         * Shows the result.
         *
         * @return the result as text.
         * @since 1.0.0
         */
        override fun toString(): String = "Nested($result)"
    }
}
