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

import com.davils.kvant.concurrency.Session
import com.davils.kvant.concurrency.internal.CreatedKey
import com.davils.kvant.concurrency.internal.EMPTY
import com.davils.kvant.concurrency.internal.awaitEarlierDeleted
import com.davils.kvant.concurrency.internal.checkStillOwned
import com.davils.kvant.concurrency.internal.keyOf
import com.davils.kvant.concurrency.internal.uniqueKey
import com.davils.kvant.concurrency.internal.withdrawingOnFailure
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.io.bytestring.ByteString

private const val READ: String = "read"
private const val WRITE: String = "write"

/**
 * A mutex that many readers may hold at once but a writer holds alone, across every client of etcd, as etcd's
 * recipe `RWMutex` does it.
 *
 * A reader waits for every writer that came before it; a writer waits for everyone that came before it. One instance
 * holds one lock at a time.
 *
 * @since 1.0.0
 */
public class EtcdReadWriteMutex internal constructor(private val session: Session, private val prefix: String) {
    @Volatile
    private var held: CreatedKey? = null

    /**
     * The creation revision of the key while a lock is held, a fencing token; `0` while none is held.
     *
     * @since 1.0.0
     */
    public val revision: Long get() = held?.revision ?: 0L

    /**
     * Waits until this instance holds the lock for reading.
     *
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun readLock() {
        locked(kind = READ, awaited = keyOf(prefix, WRITE, ""))
    }

    /**
     * Waits until this instance holds the lock for writing.
     *
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun writeLock() {
        locked(kind = WRITE, awaited = keyOf(prefix, ""))
    }

    /**
     * Releases the lock this instance holds, if any.
     *
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun unlock() {
        val current = held ?: return
        withContext(NonCancellable) { session.namespace.kv.delete(current.key) }
        held = null
    }

    /**
     * Shows the mutex by the revision it holds.
     *
     * @return the mutex as text.
     * @since 1.0.0
     */
    override fun toString(): String = "EtcdReadWriteMutex(revision=$revision)"

    private suspend fun locked(kind: String, awaited: ByteString) {
        check(held == null) { "The mutex already holds a lock; unlock it first" }
        val namespace = session.namespace
        val mine = namespace.uniqueKey(prefix = "$prefix/$kind", value = EMPTY, lease = session.lease)
        withdrawingOnFailure(withdraw = { namespace.kv.delete(mine.key) }) {
            namespace.awaitEarlierDeleted(awaited, before = mine.revision - 1)
            namespace.checkStillOwned(mine.key)
        }
        held = mine
    }
}
