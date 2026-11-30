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
import com.davils.kvant.core.internal.request.CompareSpec
import com.davils.kvant.core.internal.request.CompareTarget
import com.davils.kvant.core.internal.request.DeleteSpec
import com.davils.kvant.core.internal.request.KeySpace
import com.davils.kvant.core.internal.request.OperationSpec
import com.davils.kvant.core.internal.request.PutSpec
import com.davils.kvant.core.internal.request.RangeSpec
import com.davils.kvant.core.internal.request.TxnSpec
import com.davils.kvant.core.internal.request.WatchSpec
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.MessageBuilder
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.CompareMessage
import com.davils.kvant.core.protocol.schema.DeleteRangeRequestMessage
import com.davils.kvant.core.protocol.schema.PutRequestMessage
import com.davils.kvant.core.protocol.schema.RangeRequestMessage
import com.davils.kvant.core.protocol.schema.RequestOpMessage
import com.davils.kvant.core.protocol.schema.TxnRequestMessage
import com.davils.kvant.core.protocol.schema.WatchCreateRequestMessage

private const val FILTER_NO_PUT: Long = 0L
private const val FILTER_NO_DELETE: Long = 1L

internal fun RangeSpec.toMessage(space: KeySpace): Message = message(RangeRequestMessage) {
    set(RangeRequestMessage.KEY, space.key(key))
    set(RangeRequestMessage.RANGE_END, space.rangeEnd(key, end))
    set(RangeRequestMessage.LIMIT, limit)
    set(RangeRequestMessage.REVISION, revision)
    set(RangeRequestMessage.SORT_ORDER, sortOrder.number)
    set(RangeRequestMessage.SORT_TARGET, sortTarget.number)
    set(RangeRequestMessage.SERIALIZABLE, isSerializable)
    set(RangeRequestMessage.KEYS_ONLY, isKeysOnly)
    set(RangeRequestMessage.COUNT_ONLY, isCountOnly)
    set(RangeRequestMessage.MIN_MOD_REVISION, revisions.minModRevision)
    set(RangeRequestMessage.MAX_MOD_REVISION, revisions.maxModRevision)
    set(RangeRequestMessage.MIN_CREATE_REVISION, revisions.minCreateRevision)
    set(RangeRequestMessage.MAX_CREATE_REVISION, revisions.maxCreateRevision)
}

internal fun PutSpec.toMessage(space: KeySpace): Message = message(PutRequestMessage) {
    set(PutRequestMessage.KEY, space.key(key))
    set(PutRequestMessage.VALUE, value)
    set(PutRequestMessage.LEASE, lease)
    set(PutRequestMessage.PREV_KV, isPreviousReturned)
    set(PutRequestMessage.IGNORE_VALUE, isValueIgnored)
    set(PutRequestMessage.IGNORE_LEASE, isLeaseIgnored)
}

internal fun DeleteSpec.toMessage(space: KeySpace): Message = message(DeleteRangeRequestMessage) {
    set(DeleteRangeRequestMessage.KEY, space.key(key))
    set(DeleteRangeRequestMessage.RANGE_END, space.rangeEnd(key, end))
    set(DeleteRangeRequestMessage.PREV_KV, isPreviousReturned)
}

internal fun TxnSpec.toMessage(space: KeySpace): Message = message(TxnRequestMessage) {
    addMessages(TxnRequestMessage.COMPARE, conditions.map { condition -> condition.toMessage(space) })
    addMessages(TxnRequestMessage.SUCCESS, success.map { operation -> operation.toMessage(space) })
    addMessages(TxnRequestMessage.FAILURE, failure.map { operation -> operation.toMessage(space) })
}

internal fun WatchSpec.toMessage(space: KeySpace, watchId: Long, startAt: Long): Message =
    message(WatchCreateRequestMessage) {
        set(WatchCreateRequestMessage.KEY, space.key(key))
        set(WatchCreateRequestMessage.RANGE_END, space.rangeEnd(key, end))
        set(WatchCreateRequestMessage.START_REVISION, startAt)
        set(WatchCreateRequestMessage.PROGRESS_NOTIFY, isProgressNotified)
        set(WatchCreateRequestMessage.PREV_KV, isPreviousReturned)
        set(WatchCreateRequestMessage.WATCH_ID, watchId)
        set(WatchCreateRequestMessage.FRAGMENT, true)
        addLongs(WatchCreateRequestMessage.FILTERS, filters())
    }

internal fun TxnSpec.operationCount(): Int = maxOf(a = conditions.size, b = success.size, c = failure.size)

internal fun TxnSpec.nested(): List<TxnSpec> =
    (success + failure).filterIsInstance<OperationSpec.Txn>().map(OperationSpec.Txn::spec)

private fun WatchSpec.filters(): List<Long> =
    listOfNotNull(FILTER_NO_PUT.takeIf { isPutIgnored }, FILTER_NO_DELETE.takeIf { isDeleteIgnored })

private fun CompareSpec.toMessage(space: KeySpace): Message = message(CompareMessage) {
    set(CompareMessage.RESULT, operator.number)
    set(CompareMessage.TARGET, target.number)
    set(CompareMessage.KEY, space.key(key))
    set(CompareMessage.RANGE_END, space.rangeEnd(key, end))
    targetValue(this@toMessage)
}

private fun MessageBuilder.targetValue(spec: CompareSpec) {
    val field = when (spec.target) {
        CompareTarget.VERSION -> CompareMessage.VERSION
        CompareTarget.CREATE -> CompareMessage.CREATE_REVISION
        CompareTarget.MOD -> CompareMessage.MOD_REVISION
        CompareTarget.LEASE -> CompareMessage.LEASE
        CompareTarget.VALUE -> return set(CompareMessage.VALUE, spec.bytes)
    }
    set(field, spec.number)
}

private fun OperationSpec.toMessage(space: KeySpace): Message = message(RequestOpMessage) {
    when (val operation = this@toMessage) {
        is OperationSpec.Get -> set(RequestOpMessage.REQUEST_RANGE, operation.spec.toMessage(space))
        is OperationSpec.Put -> set(RequestOpMessage.REQUEST_PUT, operation.spec.toMessage(space))
        is OperationSpec.Delete -> set(RequestOpMessage.REQUEST_DELETE_RANGE, operation.spec.toMessage(space))
        is OperationSpec.Txn -> set(RequestOpMessage.REQUEST_TXN, operation.spec.toMessage(space))
    }
}
