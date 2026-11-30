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

package com.davils.kvant.core.kv

import com.davils.kvant.core.txn.TxnBuilder
import com.davils.kvant.core.txn.TxnResult
import kotlinx.coroutines.flow.Flow
import kotlinx.io.bytestring.ByteString

/**
 * The key-value store of etcd: reads, writes, deletions, transactions and compaction.
 *
 * Every function is safe to call from any number of coroutines at once. A read is retried on another member when the
 * member it reached fails; a write is retried only when it provably was not sent, and otherwise fails with
 * [com.davils.kvant.core.failure.EtcdFailure.OutcomeUnknown]. Every function throws
 * [com.davils.kvant.core.failure.EtcdException] when it fails; its failure names the cause.
 *
 * @since 1.0.0
 */
public interface KeyValueStore {
    /**
     * Reads a key or, with [GetBuilder.prefix], [GetBuilder.fromKey] or [GetBuilder.range], a range of keys.
     *
     * @param key the key, or the start of the range.
     * @param configure the options of the read.
     * @return the keys that matched.
     * @throws com.davils.kvant.core.failure.EtcdException if the read fails or is refused.
     * @since 1.0.0
     */
    public suspend fun get(key: ByteString, configure: GetBuilder.() -> Unit = {}): GetResult

    /**
     * Lists every key that starts with a prefix, page by page at one revision, as a cold flow.
     *
     * Each collection reads the keys anew; a page is only read when the collector asked for the keys before it, so a
     * large prefix never sits in memory at once.
     *
     * @param prefix the prefix; an empty prefix lists every key.
     * @param configure the options of the listing.
     * @return the keys in the order of their bytes.
     * @since 1.0.0
     */
    public fun list(prefix: ByteString, configure: ListBuilder.() -> Unit = {}): Flow<KeyValue>

    /**
     * Writes a key.
     *
     * @param key the key, not empty.
     * @param value the value.
     * @param configure the options of the write.
     * @return the answer, with the key before the write when [PutBuilder.isPreviousReturned] is set.
     * @throws com.davils.kvant.core.failure.EtcdException if the write fails, is refused or has an unknown outcome.
     * @since 1.0.0
     */
    public suspend fun put(key: ByteString, value: ByteString, configure: PutBuilder.() -> Unit = {}): PutResult

    /**
     * Deletes a key or a range of keys.
     *
     * @param key the key, or the start of the range.
     * @param configure the options of the deletion.
     * @return how many keys were deleted.
     * @throws com.davils.kvant.core.failure.EtcdException if the deletion fails, is refused or has an unknown outcome.
     * @since 1.0.0
     */
    public suspend fun delete(key: ByteString, configure: DeleteBuilder.() -> Unit = {}): DeleteResult

    /**
     * Runs a transaction.
     *
     * @param configure the conditions and the operations.
     * @return the answer, with the results of the branch that ran.
     * @throws com.davils.kvant.core.failure.EtcdException if the transaction fails, is refused or has an unknown
     *   outcome.
     * @since 1.0.0
     */
    public suspend fun txn(configure: TxnBuilder.() -> Unit): TxnResult

    /**
     * Compacts the history of the store up to a revision, so older revisions can no longer be read or watched.
     *
     * @param revision the revision to compact to.
     * @param isPhysical whether the call waits until the compaction is applied to the database.
     * @return the header of the answer.
     * @throws com.davils.kvant.core.failure.EtcdException if the compaction fails or is refused.
     * @since 1.0.0
     */
    public suspend fun compact(revision: Long, isPhysical: Boolean = false): ResponseHeader
}
