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
import com.davils.kvant.concurrency.internal.prefixOf
import com.davils.kvant.core.txn.ConditionsBuilder
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Creates a mutex of this session under [prefix], such as `session.mutex("/locks/billing")`.
 *
 * @receiver the session whose lease holds the mutex.
 * @param prefix the name of the mutex, 1 to 4096 characters; every contender uses the same one.
 * @return the mutex, not yet held.
 * @throws IllegalArgumentException if the prefix is empty or too long.
 * @since 1.0.0
 */
public fun Session.mutex(prefix: String): EtcdMutex = EtcdMutex(this, prefixOf(prefix))

/**
 * Creates a read-write mutex of this session under [prefix].
 *
 * @receiver the session whose lease holds the locks.
 * @param prefix the name of the mutex, 1 to 4096 characters; every contender uses the same one.
 * @return the mutex, not yet held.
 * @throws IllegalArgumentException if the prefix is empty or too long.
 * @since 1.0.0
 */
public fun Session.readWriteMutex(prefix: String): EtcdReadWriteMutex = EtcdReadWriteMutex(this, prefixOf(prefix))

/**
 * Runs [block] while holding the mutex and releases it afterwards, also when the block fails or is cancelled.
 *
 * @param T what the block returns.
 * @receiver the mutex.
 * @param block the work done under the mutex.
 * @return what the block returns.
 * @since 1.0.0
 */
public suspend fun <T> EtcdMutex.withLock(block: suspend () -> T): T {
    lock()
    try {
        return block()
    } finally {
        withContext(NonCancellable) { unlock() }
    }
}

/**
 * Adds the condition that [mutex] is still held by its contender, so that a transaction only applies while the
 * mutex is held: `kv.txn { whenever { isHeld(mutex) }; then { put(...) } }`.
 *
 * The transaction must run in the namespace of the session of the mutex.
 *
 * @receiver the conditions of a transaction.
 * @param mutex the mutex, held at the moment of the call.
 * @throws CoordinationException with [CoordinationFailure.NotHeld] if the mutex is not held, so that a transaction is
 *   never fenced by a mutex that guards nothing.
 * @since 1.0.0
 */
public fun ConditionsBuilder.isHeld(mutex: EtcdMutex) {
    val revision = mutex.revision
    if (revision == 0L) throw CoordinationException(CoordinationFailure.NotHeld)
    createRevision(mutex.key) eq revision
}
