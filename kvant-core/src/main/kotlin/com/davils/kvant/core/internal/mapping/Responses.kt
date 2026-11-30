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

package com.davils.kvant.core.internal.mapping

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.internal.request.KeySpace
import com.davils.kvant.core.kv.DeleteResult
import com.davils.kvant.core.kv.GetResult
import com.davils.kvant.core.kv.KeyValue
import com.davils.kvant.core.kv.PutResult
import com.davils.kvant.core.kv.ResponseHeader
import com.davils.kvant.core.protocol.Field
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.schema.DeleteRangeResponseMessage
import com.davils.kvant.core.protocol.schema.EventMessage
import com.davils.kvant.core.protocol.schema.KeyValueMessage
import com.davils.kvant.core.protocol.schema.PutResponseMessage
import com.davils.kvant.core.protocol.schema.RangeResponseMessage
import com.davils.kvant.core.protocol.schema.ResponseHeaderMessage
import com.davils.kvant.core.protocol.schema.ResponseOpMessage
import com.davils.kvant.core.protocol.schema.TxnResponseMessage
import com.davils.kvant.core.txn.OperationResult
import com.davils.kvant.core.txn.TxnResult
import com.davils.kvant.core.watch.WatchEvent
import com.davils.kvant.core.watch.WatchEventType
import kotlinx.io.bytestring.ByteString

private val REVISIONS: LongRange = 0L until Long.MAX_VALUE
private val EMPTY_HEADER: ResponseHeader = ResponseHeader(clusterId = 0L, memberId = 0L, revision = 0L, raftTerm = 0L)

internal fun malformed(): Nothing = throw EtcdException(EtcdFailure.Malformed)

internal fun headerOf(message: Message?): ResponseHeader {
    val header = message ?: return EMPTY_HEADER
    return ResponseHeader(
        clusterId = header.long(ResponseHeaderMessage.CLUSTER_ID),
        memberId = header.long(ResponseHeaderMessage.MEMBER_ID),
        revision = revisionOf(header.long(ResponseHeaderMessage.REVISION)),
        raftTerm = header.long(ResponseHeaderMessage.RAFT_TERM),
    )
}

internal fun KeySpace.keyOf(raw: ByteString): ByteString = strip(raw) ?: malformed()

internal fun revisionOf(raw: Long): Long {
    if (raw !in REVISIONS) malformed()
    return raw
}

internal fun KeySpace.keyValueOf(message: Message): KeyValue = KeyValue(
    key = keyOf(message.bytes(KeyValueMessage.KEY)),
    value = message.bytes(KeyValueMessage.VALUE),
    createRevision = revisionOf(message.long(KeyValueMessage.CREATE_REVISION)),
    modRevision = revisionOf(message.long(KeyValueMessage.MOD_REVISION)),
    version = message.long(KeyValueMessage.VERSION),
    lease = message.long(KeyValueMessage.LEASE),
)

internal fun KeySpace.getResultOf(message: Message): GetResult = GetResult(
    header = headerOf(message.child(RangeResponseMessage.HEADER)),
    kvsValues = message.messages(RangeResponseMessage.KVS).map(::keyValueOf),
    hasMore = message.bool(RangeResponseMessage.MORE),
    count = message.long(RangeResponseMessage.COUNT),
)

internal fun KeySpace.putResultOf(message: Message): PutResult = PutResult(
    header = headerOf(message.child(PutResponseMessage.HEADER)),
    previous = message.child(PutResponseMessage.PREV_KV)?.let(::keyValueOf),
)

internal fun KeySpace.deleteResultOf(message: Message): DeleteResult = DeleteResult(
    header = headerOf(message.child(DeleteRangeResponseMessage.HEADER)),
    deleted = message.long(DeleteRangeResponseMessage.DELETED),
    previousValues = message.messages(DeleteRangeResponseMessage.PREV_KVS).map(::keyValueOf),
)

internal fun KeySpace.txnResultOf(message: Message): TxnResult = TxnResult(
    header = headerOf(message.child(TxnResponseMessage.HEADER)),
    isSucceeded = message.bool(TxnResponseMessage.SUCCEEDED),
    resultsValues = message.messages(TxnResponseMessage.RESPONSES).map(::operationResultOf),
)

internal fun KeySpace.eventOf(message: Message): WatchEvent {
    val type = WatchEventType.of(message.long(EventMessage.TYPE)) ?: malformed()
    val current = message.child(EventMessage.KV) ?: malformed()
    return WatchEvent(
        type = type,
        kv = keyValueOf(current),
        previous = message.child(EventMessage.PREV_KV)?.let(::keyValueOf),
    )
}

private fun KeySpace.operationResultOf(message: Message): OperationResult {
    val member = message.oneOf(ONE_OF) ?: malformed()
    val inner = message.child(member) ?: malformed()
    return RESULTS.getValue(member)(inner)
}

private const val ONE_OF: String = "response"

private val RESULTS: Map<Field, KeySpace.(Message) -> OperationResult> = mapOf(
    ResponseOpMessage.RESPONSE_RANGE to { inner -> OperationResult.Got(getResultOf(inner)) },
    ResponseOpMessage.RESPONSE_PUT to { inner -> OperationResult.Put(putResultOf(inner)) },
    ResponseOpMessage.RESPONSE_DELETE_RANGE to { inner -> OperationResult.Deleted(deleteResultOf(inner)) },
    ResponseOpMessage.RESPONSE_TXN to { inner -> OperationResult.Nested(txnResultOf(inner)) },
)
