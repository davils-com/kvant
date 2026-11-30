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

package com.davils.kvant.testing.internal

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.CompactionRequestMessage
import com.davils.kvant.core.protocol.schema.CompactionResponseMessage
import com.davils.kvant.core.protocol.schema.CompareMessage
import com.davils.kvant.core.protocol.schema.DeleteRangeRequestMessage
import com.davils.kvant.core.protocol.schema.DeleteRangeResponseMessage
import com.davils.kvant.core.protocol.schema.PutRequestMessage
import com.davils.kvant.core.protocol.schema.PutResponseMessage
import com.davils.kvant.core.protocol.schema.RangeRequestMessage
import com.davils.kvant.core.protocol.schema.RangeResponseMessage
import com.davils.kvant.core.protocol.schema.RequestOpMessage
import com.davils.kvant.core.protocol.schema.ResponseOpMessage
import com.davils.kvant.core.protocol.schema.TxnRequestMessage
import com.davils.kvant.core.protocol.schema.TxnResponseMessage
import kotlinx.io.bytestring.ByteString

private const val SORT_DESCEND: Long = 2L

private val ABSENT: Version = Version(
    key = ByteString(),
    value = ByteString(),
    createRevision = 0L,
    modRevision = 0L,
    version = 0L,
    lease = 0L,
    isTombstone = false,
)

private val ORDERS: Map<Long, (Version, Message) -> Int> = mapOf(
    CompareMessage.CompareTarget.VERSION to { version, compare ->
        version.version.compareTo(compare.long(CompareMessage.VERSION))
    },
    CompareMessage.CompareTarget.CREATE to { version, compare ->
        version.createRevision.compareTo(compare.long(CompareMessage.CREATE_REVISION))
    },
    CompareMessage.CompareTarget.MOD to { version, compare ->
        version.modRevision.compareTo(compare.long(CompareMessage.MOD_REVISION))
    },
    CompareMessage.CompareTarget.LEASE to { version, compare ->
        version.lease.compareTo(compare.long(CompareMessage.LEASE))
    },
)

private val VALUE_ORDER: (Version, Message) -> Int = { version, compare ->
    Keys.compare(left = version.value, right = compare.bytes(CompareMessage.VALUE))
}

private val RESULTS: Map<Long, (Int) -> Boolean> = mapOf(
    CompareMessage.CompareResult.EQUAL to { order -> order == 0 },
    CompareMessage.CompareResult.GREATER to { order -> order > 0 },
    CompareMessage.CompareResult.LESS to { order -> order < 0 },
)

private val NOT_EQUAL: (Int) -> Boolean = { order -> order != 0 }

private val SORTS: Map<Long, Comparator<Version>> = mapOf(
    RangeRequestMessage.SortTarget.VERSION to compareBy(Version::version),
    RangeRequestMessage.SortTarget.CREATE to compareBy(Version::createRevision),
    RangeRequestMessage.SortTarget.MOD to compareBy(Version::modRevision),
    RangeRequestMessage.SortTarget.VALUE to Comparator { left, right ->
        Keys.compare(
            left = left.value,
            right = right.value,
        )
    },
)

private val KEY_SORT: Comparator<Version> = Comparator { left, right ->
    Keys.compare(
        left = left.key,
        right = right.key,
    )
}

internal class FakeKv(private val state: FakeState) {
    fun range(request: Message, caller: Caller, at: Long = 0L): Message {
        val key = request.bytes(RangeRequestMessage.KEY)
        val end = request.bytes(RangeRequestMessage.RANGE_END)
        state.auth.check(caller = caller, key = key, end = end, isWrite = false)
        val revision = request.long(RangeRequestMessage.REVISION)
        checkRevision(revision)
        val matched = state.store.range(key, end, revision.takeIf { it > 0L } ?: at).filter { version ->
            within(version, request)
        }
        val sorted = sorted(matched, request)
        val limit = request.long(RangeRequestMessage.LIMIT).takeIf { it > 0L } ?: Long.MAX_VALUE
        val isCountOnly = request.bool(RangeRequestMessage.COUNT_ONLY)
        val taken = sorted.take(limit.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
        val shown = taken.takeUnless { isCountOnly }.orEmpty()
        val isKeysOnly = request.bool(RangeRequestMessage.KEYS_ONLY)
        return message(RangeResponseMessage) {
            set(RangeResponseMessage.HEADER, state.header())
            addMessages(RangeResponseMessage.KVS, shown.map { version -> keyValueOf(version, isKeysOnly) })
            set(RangeResponseMessage.MORE, sorted.size > limit)
            set(RangeResponseMessage.COUNT, sorted.size.toLong())
        }
    }

    fun put(request: Message, caller: Caller): Message {
        val events = mutableListOf<FakeEvent>()
        var previous: Version? = null
        state.write { at ->
            previous = state.store.latest(request.bytes(PutRequestMessage.KEY), at)
            events += putAt(request, caller, at)
        }
        state.published(events)
        return putResponse(request, previous)
    }

    fun delete(request: Message, caller: Caller): Message {
        val events = mutableListOf<FakeEvent>()
        state.write { at -> events += deleteAt(request, caller, at) }
        state.published(events)
        return deleteResponse(request, events)
    }

    fun txn(request: Message, caller: Caller): Message {
        val events = mutableListOf<FakeEvent>()
        val responses = mutableListOf<Message>()
        state.write { at -> responses += txnAt(request = request, caller = caller, at = at, events = events) }
        state.published(events)
        val answered = responses.single()
        return message(TxnResponseMessage) {
            set(TxnResponseMessage.HEADER, state.header())
            set(TxnResponseMessage.SUCCEEDED, answered.bool(TxnResponseMessage.SUCCEEDED))
            addMessages(TxnResponseMessage.RESPONSES, answered.messages(TxnResponseMessage.RESPONSES))
        }
    }

    fun compact(request: Message): Message {
        val target = request.long(CompactionRequestMessage.REVISION)
        checkRevision(target)
        state.store.compact(target)
        return message(CompactionResponseMessage) { set(CompactionResponseMessage.HEADER, state.header()) }
    }

    private fun putAt(request: Message, caller: Caller, at: Long): FakeEvent {
        val key = request.bytes(PutRequestMessage.KEY)
        state.auth.check(caller = caller, key = key, end = ByteString(), isWrite = true)
        val previous = state.store.latest(key, at)
        val value = previous?.value.takeIf { request.bool(PutRequestMessage.IGNORE_VALUE) }
        val lease = previous?.lease.takeIf { request.bool(PutRequestMessage.IGNORE_LEASE) }
        val chosenLease = lease ?: request.long(PutRequestMessage.LEASE)
        state.leases.attach(chosenLease, key)
        return state.store.put(
            key = key,
            value = value ?: request.bytes(PutRequestMessage.VALUE),
            lease = chosenLease,
            at = at,
        )
    }

    private fun deleteAt(request: Message, caller: Caller, at: Long): List<FakeEvent> {
        val key = request.bytes(DeleteRangeRequestMessage.KEY)
        val end = request.bytes(DeleteRangeRequestMessage.RANGE_END)
        state.auth.check(caller = caller, key = key, end = end, isWrite = true)
        val deleted = state.store.delete(key, end, at)
        val previous = deleted.mapNotNull(FakeEvent::previous)
        previous.forEach { version -> state.leases.detach(version.lease, version.key) }
        return deleted
    }

    private fun txnAt(request: Message, caller: Caller, at: Long, events: MutableList<FakeEvent>): Message {
        val compares = request.messages(TxnRequestMessage.COMPARE)
        val isSucceeded = compares.all { compare -> passes(compare, at) }
        val branch = TxnRequestMessage.SUCCESS.takeIf { isSucceeded } ?: TxnRequestMessage.FAILURE
        val responses = request.messages(branch).map { operation ->
            operated(operation = operation, caller = caller, at = at, events = events)
        }
        return message(TxnResponseMessage) {
            set(TxnResponseMessage.HEADER, state.header())
            set(TxnResponseMessage.SUCCEEDED, isSucceeded)
            addMessages(TxnResponseMessage.RESPONSES, responses)
        }
    }

    private fun operated(operation: Message, caller: Caller, at: Long, events: MutableList<FakeEvent>): Message {
        val range = operation.child(RequestOpMessage.REQUEST_RANGE)
        val put = operation.child(RequestOpMessage.REQUEST_PUT)
        val delete = operation.child(RequestOpMessage.REQUEST_DELETE_RANGE)
        val txn = operation.child(RequestOpMessage.REQUEST_TXN)
        return message(ResponseOpMessage) {
            range?.let { inner -> set(ResponseOpMessage.RESPONSE_RANGE, range(inner, caller, at)) }
            put?.let { inner ->
                val previous = state.store.latest(inner.bytes(PutRequestMessage.KEY), at)
                events += putAt(inner, caller, at)
                set(ResponseOpMessage.RESPONSE_PUT, putResponse(inner, previous))
            }
            delete?.let { inner ->
                val deleted = deleteAt(inner, caller, at)
                events += deleted
                set(ResponseOpMessage.RESPONSE_DELETE_RANGE, deleteResponse(inner, deleted))
            }
            txn?.let { inner ->
                set(ResponseOpMessage.RESPONSE_TXN, txnAt(request = inner, caller = caller, at = at, events = events))
            }
        }
    }

    private fun passes(compare: Message, at: Long): Boolean {
        val key = compare.bytes(CompareMessage.KEY)
        val end = compare.bytes(CompareMessage.RANGE_END)
        val target = compare.long(CompareMessage.TARGET)
        val found = state.store.range(key, end, at)
        if (found.isEmpty()) return target != CompareMessage.CompareTarget.VALUE && compared(compare, ABSENT)
        return found.all { version -> compared(compare, version) }
    }

    private fun compared(compare: Message, version: Version): Boolean {
        val ordered = ORDERS[compare.long(CompareMessage.TARGET)] ?: VALUE_ORDER
        val order = ordered(version, compare)
        val accepts = RESULTS[compare.long(CompareMessage.RESULT)] ?: NOT_EQUAL
        return accepts(order)
    }

    private fun putResponse(request: Message, previous: Version?): Message = message(PutResponseMessage) {
        set(PutResponseMessage.HEADER, state.header())
        val shown = previous?.takeIf { request.bool(PutRequestMessage.PREV_KV) }
        shown?.let { kv -> set(PutResponseMessage.PREV_KV, keyValueOf(kv)) }
    }

    private fun deleteResponse(request: Message, deleted: List<FakeEvent>): Message = message(
        DeleteRangeResponseMessage,
    ) {
        set(DeleteRangeResponseMessage.HEADER, state.header())
        set(DeleteRangeResponseMessage.DELETED, deleted.size.toLong())
        val all = deleted.mapNotNull(FakeEvent::previous)
        val previous = all.takeIf { request.bool(DeleteRangeRequestMessage.PREV_KV) }
        addMessages(DeleteRangeResponseMessage.PREV_KVS, previous.orEmpty().map { kv -> keyValueOf(kv) })
    }

    private fun checkRevision(revision: Long) {
        if (revision > state.store.revision) throw FakeFailure.of(ServerError.FUTURE_REVISION)
        if (revision in 1L until state.store.compactRevision) throw FakeFailure.of(ServerError.COMPACTED)
    }

    private fun within(version: Version, request: Message): Boolean {
        val mod = RangeRequestMessage.MIN_MOD_REVISION to RangeRequestMessage.MAX_MOD_REVISION
        val create = RangeRequestMessage.MIN_CREATE_REVISION to RangeRequestMessage.MAX_CREATE_REVISION
        val isModWithin = bounded(
            value = version.modRevision,
            minimum = request.long(mod.first),
            maximum = request.long(mod.second),
        )
        return isModWithin &&
            bounded(
                value = version.createRevision,
                minimum = request.long(create.first),
                maximum = request.long(create.second),
            )
    }

    private fun bounded(value: Long, minimum: Long, maximum: Long): Boolean =
        (minimum == 0L || value >= minimum) && (maximum == 0L || value <= maximum)

    private fun sorted(versions: List<Version>, request: Message): List<Version> {
        val comparator = SORTS[request.long(RangeRequestMessage.SORT_TARGET)] ?: KEY_SORT
        val ordered = versions.sortedWith(comparator)
        if (request.long(RangeRequestMessage.SORT_ORDER) == SORT_DESCEND) return ordered.reversed()
        return ordered
    }
}
