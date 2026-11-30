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

package com.davils.kvant.concurrency.lock

import com.davils.kvant.concurrency.CoordinationException
import com.davils.kvant.concurrency.CoordinationFailure
import com.davils.kvant.concurrency.Session
import com.davils.kvant.concurrency.internal.EMPTY
import com.davils.kvant.concurrency.internal.awaitEarlierDeleted
import com.davils.kvant.concurrency.internal.firstAt
import com.davils.kvant.concurrency.internal.keyOf
import com.davils.kvant.concurrency.internal.leaseName
import com.davils.kvant.concurrency.internal.withdrawingOnFailure
import com.davils.kvant.core.kv.GetBuilder
import com.davils.kvant.core.kv.SortOrder
import com.davils.kvant.core.kv.SortTarget
import kotlinx.io.bytestring.ByteString

/**
 * A mutual exclusion across every client of etcd, held by a [Session], as etcd's own `concurrency.Mutex` does it.
 *
 * Each contender writes a key under the prefix with the lease of its session; the key with the lowest creation
 * revision holds the mutex, and the others wait for the key just before theirs to go. A holder that loses its session
 * loses the mutex, so work done under it should be fenced with [isHeld] or with [revision] as a fencing token.
 *
 * One mutex serves one coroutine at a time; contenders of one session for the same prefix share its key.
 *
 * @since 1.0.0
 */
public class EtcdMutex internal constructor(private val session: Session, prefix: String) {
    private val contenders: ByteString = keyOf(prefix, "")

    /**
     * The key of this contender, relative to the namespace of the session.
     *
     * @since 1.0.0
     */
    public val key: ByteString = keyOf(prefix, leaseName(session.lease))

    @Volatile
    private var held: Long = 0L

    /**
     * The creation revision of [key] while the mutex is held, which grows with every new holder and so serves as a
     * fencing token; `0` while it is not held.
     *
     * @since 1.0.0
     */
    public val revision: Long get() = held

    /**
     * Whether this contender holds the mutex, as far as it knows.
     *
     * @since 1.0.0
     */
    public val isHeld: Boolean get() = held != 0L

    /**
     * Waits until the mutex is held by this contender.
     *
     * A cancelled wait withdraws the contender again.
     *
     * @throws CoordinationException with [CoordinationFailure.SessionExpired] if the session lost its lease meanwhile.
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun lock() {
        val (mine, owner) = contended()
        if (mine != owner) waited(mine)
        held = mine
    }

    /**
     * Takes the mutex if nobody holds it, without waiting.
     *
     * @return whether this contender holds the mutex now.
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun tryLock(): Boolean {
        val (mine, owner) = contended()
        if (mine != owner) {
            withdrawn()
            return false
        }
        held = mine
        return true
    }

    /**
     * Releases the mutex, or withdraws from it, by deleting [key].
     *
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun unlock() {
        withdrawn()
    }

    /**
     * Shows the mutex by its key.
     *
     * @return the mutex as text.
     * @since 1.0.0
     */
    override fun toString(): String = "EtcdMutex(key=<${key.size} bytes>, revision=$revision)"

    private suspend fun contended(): Pair<Long, Long> {
        val result = session.namespace.kv.txn {
            whenever { createRevision(key) eq 0L }
            then {
                put(key = key, value = EMPTY) { lease = session.lease }
                get(contenders) { oldestFirst() }
            }
            otherwise {
                get(key)
                get(contenders) { oldestFirst() }
            }
        }
        val owner = result.firstAt(index = 1).createRevision
        val mine = result.header.revision.takeIf { result.isSucceeded } ?: result.firstAt(index = 0).createRevision
        return mine to owner
    }

    private suspend fun waited(mine: Long) {
        withdrawingOnFailure(withdraw = ::withdrawn) {
            session.namespace.awaitEarlierDeleted(contenders, before = mine - 1)
            val current = session.namespace.kv.get(key)
            if (current.count == 0L) throw CoordinationException(CoordinationFailure.SessionExpired)
        }
    }

    private suspend fun withdrawn() {
        held = 0L
        session.namespace.kv.delete(key)
    }

    private fun GetBuilder.oldestFirst() {
        prefix()
        sort(SortTarget.CREATE, SortOrder.ASCEND)
        limit = 1L
    }
}
