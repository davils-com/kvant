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

import com.davils.kvant.concurrency.internal.awaitPut
import com.davils.kvant.concurrency.internal.keyOf
import com.davils.kvant.concurrency.internal.oldest
import com.davils.kvant.concurrency.internal.uniqueKey
import com.davils.kvant.core.kv.KeyValue
import com.davils.kvant.core.namespace.Namespace
import kotlinx.io.bytestring.ByteString

/**
 * A queue of work items that every client of etcd shares, first in first out, as etcd's recipe `Queue` does it.
 *
 * Each item is taken by exactly one consumer; items belong to no lease, so they wait until someone takes them.
 *
 * @since 1.0.0
 */
public class WorkQueue internal constructor(private val namespace: Namespace, private val prefix: String) {
    private val items: ByteString = keyOf(prefix, "")

    /**
     * Adds an item at the end of the queue.
     *
     * @param value the item.
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun enqueue(value: ByteString) {
        namespace.uniqueKey(prefix = prefix, value = value, lease = 0L)
    }

    /**
     * Takes the first item, waiting until there is one.
     *
     * @return the item.
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun dequeue(): ByteString {
        var taken: ByteString? = null
        while (taken == null) taken = tried()
        return taken
    }

    /**
     * Shows the queue.
     *
     * @return the queue as text.
     * @since 1.0.0
     */
    override fun toString(): String = "WorkQueue(prefix=<${prefix.length} chars>)"

    private suspend fun tried(): ByteString? {
        val (first, revision) = namespace.oldest(items)
        if (first == null) {
            namespace.awaitPut(items, revision + 1)
            return null
        }
        return namespace.taken(first)
    }
}

internal suspend fun Namespace.taken(item: KeyValue): ByteString? {
    val result = kv.txn {
        whenever { modRevision(item.key) eq item.modRevision }
        then { delete(item.key) }
    }
    return item.value.takeIf { result.isSucceeded }
}
