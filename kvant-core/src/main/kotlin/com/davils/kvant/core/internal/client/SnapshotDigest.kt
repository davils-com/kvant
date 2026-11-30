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

package com.davils.kvant.core.internal.client

import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import java.security.MessageDigest

private const val DIGEST_BYTES: Int = 32
private const val ALGORITHM: String = "SHA-256"

internal class SnapshotDigest(private val maxBytes: Long) {
    private val digest: MessageDigest = MessageDigest.getInstance(ALGORITHM)
    private var tail: ByteArray = ByteArray(0)
    private var total: Long = 0L

    fun update(chunk: ByteArray) {
        total += chunk.size
        if (total > maxBytes) throw EtcdException(EtcdFailure.Malformed)
        val joined = tail + chunk
        val hashed = (joined.size - DIGEST_BYTES).coerceAtLeast(0)
        digest.update(joined, 0, hashed)
        tail = joined.copyOfRange(fromIndex = hashed, toIndex = joined.size)
    }

    fun verify() {
        val isComplete = tail.size == DIGEST_BYTES && MessageDigest.isEqual(digest.digest(), tail)
        if (!isComplete) throw EtcdException(EtcdFailure.Malformed)
    }
}
