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

package com.davils.kvant.concurrency.internal

import com.davils.kore.core.random.SecureEntropy
import com.davils.kvant.core.kv.GetResult
import com.davils.kvant.core.kv.KeyValue
import com.davils.kvant.core.namespace.Namespace
import com.davils.kvant.core.txn.OperationResult
import com.davils.kvant.core.txn.TxnResult
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString

private const val HEX: Int = 16
private const val MAX_PREFIX_LENGTH: Int = 4096

internal val EMPTY: ByteString = ByteString()

internal fun prefixOf(prefix: String): String {
    require(prefix.length in 1..MAX_PREFIX_LENGTH) { "A prefix holds 1 to $MAX_PREFIX_LENGTH characters" }
    return prefix
}

internal fun keyOf(vararg parts: String): ByteString = parts.joinToString(separator = "/").encodeToByteString()

internal fun leaseName(lease: Long): String = lease.toString(HEX)

internal fun TxnResult.gotAt(index: Int): GetResult = (results[index] as OperationResult.Got).result

internal fun GetResult.first(): KeyValue? = kvs.firstOrNull()

internal fun TxnResult.firstAt(index: Int): KeyValue = gotAt(index).kvs.first()

internal suspend fun Namespace.uniqueKey(prefix: String, value: ByteString, lease: Long): CreatedKey {
    while (true) {
        val suffix = SecureEntropy.nextLong().toULong()
        val key = keyOf(prefix, suffix.toString(HEX))
        val result = withdrawingOnFailure(withdraw = { kv.delete(key) }) {
            kv.txn {
                whenever { createRevision(key) eq 0L }
                then { put(key = key, value = value) { this.lease = lease } }
            }
        }
        if (result.isSucceeded) return CreatedKey(key, result.header.revision)
    }
}
