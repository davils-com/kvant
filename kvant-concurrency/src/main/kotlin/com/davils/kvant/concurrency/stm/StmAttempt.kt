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

package com.davils.kvant.concurrency.stm

import com.davils.kvant.core.namespace.Namespace
import kotlinx.io.bytestring.ByteString

internal class StmAttempt(private val namespace: Namespace, private val isolation: Isolation) : StmTransaction {
    private val reads: MutableMap<ByteString, Read> = mutableMapOf()
    private val writes: MutableMap<ByteString, Write> = linkedMapOf()
    private var snapshot: Long = 0L

    override suspend fun get(key: ByteString): ByteString? {
        val written = writes[key] ?: return readOf(key).value
        return written.value
    }

    override suspend fun modRevision(key: ByteString): Long = readOf(key).modRevision

    override fun put(key: ByteString, value: ByteString, lease: Long) {
        writes[key] = Write(value, lease)
    }

    override fun delete(key: ByteString) {
        writes[key] = Write(value = null, lease = 0L)
    }

    suspend fun prefetched(keys: List<ByteString>) {
        keys.forEach { key -> readOf(key) }
    }

    suspend fun committed(): Boolean {
        if (writes.isEmpty() && !isolation.isAlwaysValidated) return true
        val deleted = writes.filterValues { write -> write.value == null }.keys
        val result = namespace.kv.txn {
            whenever {
                if (isolation.isReadChecked) reads.forEach { (key, read) -> modRevision(key) eq read.modRevision }
                if (isolation.isWriteChecked && snapshot > 0L) {
                    writes.keys.forEach { key ->
                        modRevision(
                            key,
                        ) lt snapshot + 1
                    }
                }
            }
            then {
                deleted.forEach { key -> delete(key) }
                writes.forEach { (key, write) ->
                    write.value?.let { value ->
                        put(
                            key = key,
                            value = value,
                        ) { lease = write.lease }
                    }
                }
            }
        }
        return result.isSucceeded
    }

    private suspend fun readOf(key: ByteString): Read = reads[key] ?: fetched(key)

    private suspend fun fetched(key: ByteString): Read {
        val pinned = snapshot.takeIf { isolation.isPinned } ?: 0L
        val result = namespace.kv.get(key) { revision = pinned }
        if (snapshot == 0L) snapshot = result.header.revision
        val found = result.kvs.firstOrNull()
        val read = Read(value = found?.value, modRevision = found?.modRevision ?: 0L)
        reads[key] = read
        return read
    }

    private class Read(val value: ByteString?, val modRevision: Long)

    private class Write(val value: ByteString?, val lease: Long)
}
