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

import com.davils.kvant.concurrency.Session
import com.davils.kvant.concurrency.internal.CreatedKey
import com.davils.kvant.concurrency.internal.EMPTY
import com.davils.kvant.concurrency.internal.awaitDeleted
import com.davils.kvant.concurrency.internal.awaitPut
import com.davils.kvant.concurrency.internal.keyOf
import com.davils.kvant.concurrency.internal.uniqueKey
import com.davils.kvant.concurrency.internal.withdrawingOnFailure
import com.davils.kvant.core.kv.SortOrder
import com.davils.kvant.core.kv.SortTarget

/**
 * A barrier that lets a fixed number of participants start together and finish together, as etcd's recipe
 * `DoubleBarrier` does it.
 *
 * A participant that loses its session leaves the barrier, so the others are not held forever.
 *
 * @property count how many participants the barrier waits for.
 * @since 1.0.0
 */
public class DoubleBarrier internal constructor(
    private val session: Session,
    private val prefix: String,
    public val count: Int,
) {
    private val waiters = keyOf(prefix, WAITERS, "")
    private val ready = keyOf(prefix, READY)

    @Volatile
    private var entered: CreatedKey? = null

    /**
     * Joins the barrier and waits until [count] participants joined.
     *
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun enter() {
        val namespace = session.namespace
        val mine = namespace.uniqueKey(prefix = "$prefix/$WAITERS", value = EMPTY, lease = session.lease)
        withdrawingOnFailure(withdraw = { namespace.kv.delete(mine.key) }) {
            val joined = namespace.kv.get(waiters) { prefix() }
            if (joined.count >= count) namespace.kv.put(key = ready, value = EMPTY)
            namespace.awaitPut(ready, mine.revision + 1)
        }
        entered = mine
    }

    /**
     * Leaves the barrier and waits until every participant left.
     *
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun leave() {
        val mine = entered ?: return
        var isLeft = false
        while (!isLeft) isLeft = stepped(mine)
        entered = null
    }

    /**
     * Shows the barrier by its count.
     *
     * @return the barrier as text.
     * @since 1.0.0
     */
    override fun toString(): String = "DoubleBarrier(count=$count)"

    private suspend fun stepped(mine: CreatedKey): Boolean {
        val namespace = session.namespace
        val result = namespace.kv.get(waiters) {
            prefix()
            sort(SortTarget.CREATE, SortOrder.ASCEND)
        }
        val all = result.kvs
        if (all.size <= 1) {
            namespace.kv.delete(ready)
            namespace.kv.delete(mine.key)
            return true
        }
        val lowest = all.first()
        val isLowest = lowest.key == mine.key
        val awaited = all.last().takeIf { isLowest } ?: lowest
        if (!isLowest) namespace.kv.delete(mine.key)
        namespace.awaitDeleted(awaited.key, result.header.revision + 1)
        return false
    }

    private companion object {
        const val WAITERS: String = "waiters"
        const val READY: String = "ready"
    }
}
