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

package com.davils.kvant.sync.fixture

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

class RotatingStore(private val writer: KeyValueStore, private val readers: List<KeyValueStore>) : KeyValueStore {
    private var next: Int = 0

    override suspend fun get(key: ByteString, configure: GetBuilder.() -> Unit): GetResult {
        val reader = readers[next % readers.size]
        next += 1
        return reader.get(key, configure)
    }

    override fun list(prefix: ByteString, configure: ListBuilder.() -> Unit): Flow<KeyValue> =
        writer.list(prefix, configure)

    override suspend fun put(key: ByteString, value: ByteString, configure: PutBuilder.() -> Unit): PutResult =
        writer.put(key, value, configure)

    override suspend fun delete(key: ByteString, configure: DeleteBuilder.() -> Unit): DeleteResult =
        writer.delete(key, configure)

    override suspend fun txn(configure: TxnBuilder.() -> Unit): TxnResult = writer.txn(configure)

    override suspend fun compact(revision: Long, isPhysical: Boolean): ResponseHeader =
        writer.compact(revision, isPhysical)
}
