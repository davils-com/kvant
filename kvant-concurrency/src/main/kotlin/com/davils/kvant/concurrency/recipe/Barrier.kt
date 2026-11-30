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

package com.davils.kvant.concurrency.recipe

import com.davils.kvant.concurrency.internal.EMPTY
import com.davils.kvant.concurrency.internal.awaitDeleted
import com.davils.kvant.core.namespace.Namespace
import kotlinx.io.bytestring.ByteString

/**
 * A barrier that holds every waiter until it is released, as etcd's recipe `Barrier` does it.
 *
 * The barrier is up while its key exists; it belongs to no lease, so it stays up until someone releases it.
 *
 * @since 1.0.0
 */
public class Barrier internal constructor(private val namespace: Namespace, private val key: ByteString) {
    /**
     * Raises the barrier unless it is up already.
     *
     * @return whether this call raised it.
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun hold(): Boolean {
        val result = namespace.kv.txn {
            whenever { createRevision(key) eq 0L }
            then { put(key = key, value = EMPTY) }
        }
        return result.isSucceeded
    }

    /**
     * Releases the barrier and so every waiter.
     *
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun release() {
        namespace.kv.delete(key)
    }

    /**
     * Waits until the barrier is down; returns at once if it is.
     *
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun await() {
        val result = namespace.kv.get(key)
        if (result.count == 0L) return
        namespace.awaitDeleted(key, result.header.revision + 1)
    }

    /**
     * Shows the barrier by the size of its key.
     *
     * @return the barrier as text.
     * @since 1.0.0
     */
    override fun toString(): String = "Barrier(key=<${key.size} bytes>)"
}
