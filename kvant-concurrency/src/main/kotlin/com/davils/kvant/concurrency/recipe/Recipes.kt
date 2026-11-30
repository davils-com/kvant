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
import com.davils.kvant.concurrency.internal.keyOf
import com.davils.kvant.concurrency.internal.prefixOf
import com.davils.kvant.core.namespace.Namespace

private const val MAX_PARTICIPANTS: Int = 65_536

/**
 * Creates a barrier under [key].
 *
 * @receiver the client or namespace the barrier lives in.
 * @param key the name of the barrier, 1 to 4096 characters.
 * @return the barrier.
 * @throws IllegalArgumentException if the key is empty or too long.
 * @since 1.0.0
 */
public fun Namespace.barrier(key: String): Barrier = Barrier(this, keyOf(prefixOf(key)))

/**
 * Creates a double barrier of this session under [prefix] for [count] participants.
 *
 * @receiver the session whose lease holds the place of the participant.
 * @param prefix the name of the barrier, 1 to 4096 characters; every participant uses the same one.
 * @param count how many participants the barrier waits for, from 1 to 65536.
 * @return the barrier, not yet entered.
 * @throws IllegalArgumentException if the prefix or the count is out of bounds.
 * @since 1.0.0
 */
public fun Session.doubleBarrier(prefix: String, count: Int): DoubleBarrier {
    require(count in 1..MAX_PARTICIPANTS) { "A double barrier waits for 1 to $MAX_PARTICIPANTS participants" }
    return DoubleBarrier(session = this, prefix = prefixOf(prefix), count = count)
}

/**
 * Creates a work queue under [prefix].
 *
 * @receiver the client or namespace the queue lives in.
 * @param prefix the name of the queue, 1 to 4096 characters.
 * @return the queue.
 * @throws IllegalArgumentException if the prefix is empty or too long.
 * @since 1.0.0
 */
public fun Namespace.workQueue(prefix: String): WorkQueue = WorkQueue(this, prefixOf(prefix))

/**
 * Creates a work queue with priorities under [prefix].
 *
 * @receiver the client or namespace the queue lives in.
 * @param prefix the name of the queue, 1 to 4096 characters.
 * @return the queue.
 * @throws IllegalArgumentException if the prefix is empty or too long.
 * @since 1.0.0
 */
public fun Namespace.priorityWorkQueue(prefix: String): PriorityWorkQueue = PriorityWorkQueue(this, prefixOf(prefix))
