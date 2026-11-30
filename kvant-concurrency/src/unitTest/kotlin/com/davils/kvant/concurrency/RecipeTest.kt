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

package com.davils.kvant.concurrency

import com.davils.kvant.concurrency.fixture.bytes
import com.davils.kvant.concurrency.fixture.sessions
import com.davils.kvant.concurrency.fixture.text
import com.davils.kvant.concurrency.fixture.withEtcd
import com.davils.kvant.concurrency.fixture.write
import com.davils.kvant.concurrency.recipe.PriorityWorkQueue
import com.davils.kvant.concurrency.recipe.barrier
import com.davils.kvant.concurrency.recipe.doubleBarrier
import com.davils.kvant.concurrency.recipe.priorityWorkQueue
import com.davils.kvant.concurrency.recipe.taken
import com.davils.kvant.concurrency.recipe.workQueue
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

private const val ITEM: String = "/item"
private val SETTLE = 300.milliseconds

class RecipeTest : FunSpec({
    test("a barrier holds its waiters until it is released") {
        withEtcd { _, client ->
            val barrier = client.barrier("/barrier")
            barrier.await()
            barrier.hold() shouldBe true
            barrier.hold() shouldBe false
            val waiter = async(start = CoroutineStart.UNDISPATCHED) { barrier.await() }
            delay(SETTLE)
            waiter.isCompleted shouldBe false
            barrier.release()
            waiter.await()
            barrier.toString() shouldContain "Barrier("
        }
    }

    test("a double barrier lets its participants start and finish together") {
        withEtcd { _, client ->
            val sessions = client.sessions(this, count = 3)
            val barriers = sessions.map { session -> session.doubleBarrier("/double", count = 3) }
            barriers.first().leave()
            val early = barriers.take(2)
            val entered = early.map { barrier -> async(start = CoroutineStart.UNDISPATCHED) { barrier.enter() } }
            delay(SETTLE)
            entered.count { job -> job.isCompleted } shouldBe 0
            barriers.last().enter()
            entered.awaitAll()
            val left = barriers.map { barrier -> async { barrier.leave() } }
            left.awaitAll()
            barriers.first().toString() shouldContain "count=3"
            val session = client.sessions(this, count = 1).single()
            shouldThrow<IllegalArgumentException> { session.doubleBarrier("/d", count = 0) }
            shouldThrow<IllegalArgumentException> { session.doubleBarrier("/d", count = 65_537) }
            client.kv.put(key = "/late/ready".bytes, value = "".bytes)
            withTimeoutOrNull(SETTLE) { session.doubleBarrier("/late", count = 2).enter() } shouldBe null
        }
    }

    test("a work queue hands out every item once, first in first out") {
        withEtcd { _, client ->
            val queue = client.workQueue("/queue")
            val waiting = async(start = CoroutineStart.UNDISPATCHED) { queue.dequeue() }
            delay(SETTLE)
            queue.enqueue("a".bytes)
            waiting.await().text shouldBe "a"
            listOf("b", "c", "d").forEach { item -> queue.enqueue(item.bytes) }
            queue.dequeue().text shouldBe "b"
            val consumers = List(2) { async { queue.dequeue().text } }
            consumers.awaitAll() shouldContainExactlyInAnyOrder listOf("c", "d")
            queue.toString() shouldContain "WorkQueue("
        }
    }

    test("an item that changed since it was seen is not taken") {
        withEtcd { _, client ->
            client.write(ITEM to "1")
            val seen = client.kv.get(ITEM.bytes).kvs
            client.write(ITEM to "2")
            client.taken(seen.single()) shouldBe null
            val current = client.kv.get(ITEM.bytes).kvs
            client.taken(current.single())?.text shouldBe "2"
        }
    }

    test("a priority queue hands out the lowest priority number first") {
        withEtcd { _, client ->
            val queue = client.priorityWorkQueue("/priority")
            val waiting = async(start = CoroutineStart.UNDISPATCHED) { queue.dequeue() }
            delay(SETTLE)
            queue.enqueue("first".bytes, priority = 3)
            waiting.await().text shouldBe "first"
            queue.enqueue("low".bytes, priority = 9)
            queue.enqueue("high".bytes, priority = 1)
            queue.enqueue("next".bytes, priority = 1)
            List(3) { queue.dequeue().text } shouldContainExactly listOf("high", "next", "low")
            shouldThrow<IllegalArgumentException> { queue.enqueue("x".bytes, PriorityWorkQueue.MAX_PRIORITY + 1) }
            shouldThrow<IllegalArgumentException> { queue.enqueue("x".bytes, priority = -1) }
            queue.toString() shouldContain "PriorityWorkQueue("
        }
    }
})
