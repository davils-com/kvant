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

package com.davils.kvant.core.internal.client

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.internal.mapping.deleteResultOf
import com.davils.kvant.core.internal.mapping.getResultOf
import com.davils.kvant.core.internal.mapping.headerOf
import com.davils.kvant.core.internal.mapping.nested
import com.davils.kvant.core.internal.mapping.operationCount
import com.davils.kvant.core.internal.mapping.putResultOf
import com.davils.kvant.core.internal.mapping.toMessage
import com.davils.kvant.core.internal.mapping.txnResultOf
import com.davils.kvant.core.internal.request.KeySpace
import com.davils.kvant.core.internal.request.TxnSpec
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
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.CompactionRequestMessage
import com.davils.kvant.core.protocol.schema.CompactionResponseMessage
import com.davils.kvant.core.protocol.schema.KvService
import com.davils.kvant.core.txn.TxnBuilder
import com.davils.kvant.core.txn.TxnResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.io.bytestring.ByteString

internal class KvClient(
    private val space: KeySpace,
    private val invoker: Invoker,
    private val maxTransactionOperations: Int,
) : KeyValueStore {
    override suspend fun get(key: ByteString, configure: GetBuilder.() -> Unit): GetResult {
        val builder = GetBuilder()
        builder.configure()
        val request = builder.build(key).toMessage(space)
        val response = invoker.unary(UnaryCall(KvService.RANGE, request, isWrite = false))
        return space.getResultOf(response)
    }

    override fun list(prefix: ByteString, configure: ListBuilder.() -> Unit): Flow<KeyValue> = flow {
        val options = ListBuilder()
        options.configure()
        options.checked()
        var page = Page(start = prefix, revision = options.revision)
        while (true) {
            val result = get(page.start) {
                range(KeySpace.prefixEnd(prefix))
                limit = options.pageSize.toLong()
                revision = page.revision
                isKeysOnly = options.isKeysOnly
                isSerializable = options.isSerializable
            }
            result.kvs.forEach { kv -> emit(kv) }
            val last = result.kvs.lastOrNull()
            if (!result.hasMore || last == null) break
            page = Page(start = successorOf(last.key), revision = result.header.revision)
        }
    }

    override suspend fun put(key: ByteString, value: ByteString, configure: PutBuilder.() -> Unit): PutResult {
        val builder = PutBuilder()
        builder.configure()
        val request = builder.build(key, value).toMessage(space)
        val response = invoker.unary(UnaryCall(KvService.PUT, request, isWrite = true))
        return space.putResultOf(response)
    }

    override suspend fun delete(key: ByteString, configure: DeleteBuilder.() -> Unit): DeleteResult {
        val builder = DeleteBuilder()
        builder.configure()
        val request = builder.build(key).toMessage(space)
        val response = invoker.unary(UnaryCall(KvService.DELETE_RANGE, request, isWrite = true))
        return space.deleteResultOf(response)
    }

    override suspend fun txn(configure: TxnBuilder.() -> Unit): TxnResult {
        val builder = TxnBuilder()
        builder.configure()
        val spec = builder.build()
        checkSize(spec)
        val response = invoker.unary(UnaryCall(KvService.TXN, spec.toMessage(space), isWrite = true))
        return space.txnResultOf(response)
    }

    override suspend fun compact(revision: Long, isPhysical: Boolean): ResponseHeader {
        if (revision <= 0L) throw EtcdException(EtcdFailure.Refused(ClientViolationCodes.INVALID_REQUEST))
        val request = message(CompactionRequestMessage) {
            set(CompactionRequestMessage.REVISION, revision)
            set(CompactionRequestMessage.PHYSICAL, isPhysical)
        }
        val response = invoker.unary(UnaryCall(KvService.COMPACT, request, isWrite = true))
        return headerOf(response.child(CompactionResponseMessage.HEADER))
    }

    private fun checkSize(spec: TxnSpec) {
        val isTooLarge = spec.operationCount() > maxTransactionOperations
        if (isTooLarge) throw EtcdException(EtcdFailure.Refused(ClientViolationCodes.TRANSACTION_TOO_LARGE))
        spec.nested().forEach(::checkSize)
    }

    private class Page(val start: ByteString, val revision: Long)

    private companion object {
        fun successorOf(key: ByteString): ByteString = KeySpace.concat(first = key, second = ByteString(byteArrayOf(0)))
    }
}
