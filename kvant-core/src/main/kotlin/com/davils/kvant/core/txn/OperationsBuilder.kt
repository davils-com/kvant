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
import com.davils.kvant.core.internal.request.OperationSpec
import com.davils.kvant.core.kv.DeleteBuilder
import com.davils.kvant.core.kv.GetBuilder
import com.davils.kvant.core.kv.PutBuilder
import kotlinx.io.bytestring.ByteString

/**
 * The operations of one branch of a transaction, used by [TxnBuilder.then] and [TxnBuilder.otherwise]; they run in
 * their order, atomically, at one revision.
 *
 * A builder is not thread-safe and is used only inside its block.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class OperationsBuilder internal constructor(private val depth: Int) {
    internal val operations: MutableList<OperationSpec> = mutableListOf()

    /**
     * Reads a key or a range.
     *
     * @param key the key, or the start of the range.
     * @param configure the options of the read.
     * @throws com.davils.kvant.core.failure.EtcdException if the read is not valid.
     * @since 1.0.0
     */
    public fun get(key: ByteString, configure: GetBuilder.() -> Unit = {}) {
        val builder = GetBuilder()
        builder.configure()
        operations += OperationSpec.Get(builder.build(key))
    }

    /**
     * Writes a key.
     *
     * @param key the key.
     * @param value the value.
     * @param configure the options of the write.
     * @throws com.davils.kvant.core.failure.EtcdException if the write is not valid.
     * @since 1.0.0
     */
    public fun put(key: ByteString, value: ByteString, configure: PutBuilder.() -> Unit = {}) {
        val builder = PutBuilder()
        builder.configure()
        operations += OperationSpec.Put(builder.build(key, value))
    }

    /**
     * Deletes a key or a range.
     *
     * @param key the key, or the start of the range.
     * @param configure the options of the deletion.
     * @throws com.davils.kvant.core.failure.EtcdException if the deletion is not valid.
     * @since 1.0.0
     */
    public fun delete(key: ByteString, configure: DeleteBuilder.() -> Unit = {}) {
        val builder = DeleteBuilder()
        builder.configure()
        operations += OperationSpec.Delete(builder.build(key))
    }

    /**
     * Runs a nested transaction, at most [com.davils.kvant.core.Limits.MAX_TRANSACTION_DEPTH] deep.
     *
     * @param configure the nested transaction.
     * @throws com.davils.kvant.core.failure.EtcdException if the transaction nests too deep.
     * @since 1.0.0
     */
    public fun txn(configure: TxnBuilder.() -> Unit) {
        val builder = TxnBuilder(depth + 1)
        builder.configure()
        operations += OperationSpec.Txn(builder.build())
    }
}
