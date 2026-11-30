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

package com.davils.kvant.sync

import com.davils.kvant.core.kv.DeleteBuilder
import com.davils.kvant.core.kv.DeleteResult
import com.davils.kvant.core.kv.GetBuilder
import com.davils.kvant.core.kv.GetResult
import com.davils.kvant.core.kv.KeyValue
import com.davils.kvant.core.kv.KeyValueStore
import com.davils.kvant.core.kv.ListBuilder
import com.davils.kvant.core.kv.PutBuilder
import com.davils.kvant.core.kv.PutResult
import com.davils.kvant.core.kv.ResponseHeader
import com.davils.kvant.core.txn.TxnBuilder
import com.davils.kvant.core.txn.TxnResult
import kotlinx.coroutines.flow.Flow
import kotlinx.io.bytestring.ByteString
import java.util.concurrent.atomic.AtomicLong

internal class OrderedStore(private val delegate: KeyValueStore, private val settings: OrderingSettings) :
    KeyValueStore {
    private val newest: AtomicLong = AtomicLong()

    override suspend fun get(key: ByteString, configure: GetBuilder.() -> Unit): GetResult {
        var answered = 0L
        repeat(settings.maxAttempts) {
            val seen = newest.get()
            val result = delegate.get(key, configure)
            answered = result.header.revision
            if (answered >= seen) return result.also { seen(answered) }
        }
        throw OrderViolationException(seen = newest.get(), answered = answered)
    }

    override fun list(prefix: ByteString, configure: ListBuilder.() -> Unit): Flow<KeyValue> =
        delegate.list(prefix, configure)

    override suspend fun put(key: ByteString, value: ByteString, configure: PutBuilder.() -> Unit): PutResult =
        delegate.put(key, value, configure).also { result -> seen(result.header.revision) }

    override suspend fun delete(key: ByteString, configure: DeleteBuilder.() -> Unit): DeleteResult =
        delegate.delete(key, configure).also { result -> seen(result.header.revision) }

    override suspend fun txn(configure: TxnBuilder.() -> Unit): TxnResult =
        delegate.txn(configure).also { result -> seen(result.header.revision) }

    override suspend fun compact(revision: Long, isPhysical: Boolean): ResponseHeader =
        delegate.compact(revision, isPhysical).also { header -> seen(header.revision) }

    override fun toString(): String = "OrderedStore(newest=${newest.get()})"

    private fun seen(revision: Long) {
        newest.accumulateAndGet(revision, ::maxOf)
    }
}
