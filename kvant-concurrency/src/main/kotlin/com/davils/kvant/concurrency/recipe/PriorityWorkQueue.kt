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
import com.davils.kvant.concurrency.internal.first
import com.davils.kvant.concurrency.internal.keyOf
import com.davils.kvant.concurrency.internal.oldest
import com.davils.kvant.concurrency.internal.uniqueKey
import com.davils.kvant.core.kv.SortOrder
import com.davils.kvant.core.kv.SortTarget
import com.davils.kvant.core.namespace.Namespace
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.decodeToString
import kotlinx.io.bytestring.encodeToByteString

private const val PRIORITY_DIGITS: Int = 5

/**
 * A queue of work items that every client of etcd shares, lowest priority number first and first in first out
 * within a priority, as etcd's recipe `PriorityQueue` does it.
 *
 * @since 1.0.0
 */
public class PriorityWorkQueue internal constructor(private val namespace: Namespace, private val prefix: String) {
    private val items: ByteString = keyOf(prefix, "")

    /**
     * Adds an item with a priority.
     *
     * @param value the item.
     * @param priority the priority, from 0, which is taken first, to [MAX_PRIORITY].
     * @throws IllegalArgumentException if the priority is out of bounds.
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun enqueue(value: ByteString, priority: Int) {
        require(priority in 0..MAX_PRIORITY) { "A priority lies in 0..$MAX_PRIORITY" }
        val bucket = keyOf(prefix, priority.toString().padStart(PRIORITY_DIGITS, '0'))
        namespace.uniqueKey(prefix = bucket.decodeToString(), value = value, lease = 0L)
    }

    /**
     * Takes the first item of the lowest priority number, waiting until there is one.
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
    override fun toString(): String = "PriorityWorkQueue(prefix=<${prefix.length} chars>)"

    private suspend fun tried(): ByteString? {
        val lowest = namespace.kv.get(items) {
            prefix()
            sort(SortTarget.KEY, SortOrder.ASCEND)
            limit = 1L
            isKeysOnly = true
        }
        val key = lowest.first()?.key
        if (key == null) {
            namespace.awaitPut(items, lowest.header.revision + 1)
            return null
        }
        val bucket = key.decodeToString().substringBeforeLast('/') + "/"
        val (first, _) = namespace.oldest(bucket.encodeToByteString())
        return first?.let { item -> namespace.taken(item) }
    }

    /**
     * The bounds of a priority.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The highest priority number, taken last.
         *
         * @since 1.0.0
         */
        public const val MAX_PRIORITY: Int = 65_535
    }
}
