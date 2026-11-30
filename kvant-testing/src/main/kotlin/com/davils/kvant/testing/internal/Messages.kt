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
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.EventMessage
import com.davils.kvant.core.protocol.schema.KeyValueMessage
import com.davils.kvant.core.protocol.schema.ResponseHeaderMessage

internal const val CLUSTER_ID: Long = 0x1C1C_1C1CL

internal fun headerOf(revision: Long, memberId: Long): Message = message(ResponseHeaderMessage) {
    set(ResponseHeaderMessage.CLUSTER_ID, CLUSTER_ID)
    set(ResponseHeaderMessage.MEMBER_ID, memberId)
    set(ResponseHeaderMessage.REVISION, revision)
    set(ResponseHeaderMessage.RAFT_TERM, 1L)
}

internal fun keyValueOf(version: Version, isKeysOnly: Boolean = false): Message = message(KeyValueMessage) {
    set(KeyValueMessage.KEY, version.key)
    set(KeyValueMessage.CREATE_REVISION, version.createRevision)
    set(KeyValueMessage.MOD_REVISION, version.modRevision)
    set(KeyValueMessage.VERSION, version.version)
    set(KeyValueMessage.LEASE, version.lease)
    if (!isKeysOnly) set(KeyValueMessage.VALUE, version.value)
}

internal fun eventOf(event: FakeEvent, isPreviousReturned: Boolean): Message = message(EventMessage) {
    set(EventMessage.TYPE, event.current.isTombstone.compareTo(false))
    set(EventMessage.KV, keyValueOf(event.current))
    val previous = event.previous?.takeIf { isPreviousReturned }
    previous?.let { kv -> set(EventMessage.PREV_KV, keyValueOf(kv)) }
}
