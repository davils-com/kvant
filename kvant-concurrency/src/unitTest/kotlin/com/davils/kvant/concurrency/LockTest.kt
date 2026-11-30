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
import com.davils.kvant.concurrency.fixture.countOf
import com.davils.kvant.concurrency.fixture.sessions
import com.davils.kvant.concurrency.fixture.withEtcd
import com.davils.kvant.concurrency.lock.isHeld
import com.davils.kvant.concurrency.lock.mutex
import com.davils.kvant.concurrency.lock.readWriteMutex
import com.davils.kvant.concurrency.lock.withLock
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

private const val LOCK: String = "/locks/a"
private const val FENCED: String = "/fenced"
private val SETTLE = 300.milliseconds

class LockTest : FunSpec({
    context("a mutex") {
        test("is held by one contender at a time, in the order they came") {
            withEtcd { _, client ->
                val (first, second) = client.sessions(this, count = 2)
                val held = first.mutex(LOCK)
                val waiting = second.mutex(LOCK)
                held.lock()
                held.isHeld shouldBe true
                waiting.tryLock() shouldBe false
                client.countOf(LOCK) shouldBe 1L
                val acquired = async(start = CoroutineStart.UNDISPATCHED) { waiting.lock() }
                delay(SETTLE)
                acquired.isCompleted shouldBe false
                val fence = held.revision
                held.unlock()
                acquired.await()
                waiting.revision shouldBeGreaterThan fence
                held.isHeld shouldBe false
                held.toString() shouldContain "revision=0"
                waiting.unlock()
            }
        }

        test("fences writes by whether it is still held") {
            withEtcd { _, client ->
                val (first, second) = client.sessions(this, count = 2)
                val stale = first.mutex(LOCK)
                stale.lock()
                val guarded = client.kv.txn {
                    whenever { isHeld(stale) }
                    then { put(key = FENCED.bytes, value = "1".bytes) }
                }
                guarded.isSucceeded shouldBe true
                val revision = stale.revision
                first.close()
                second.mutex(LOCK).lock()
                val late = client.kv.txn {
                    whenever { createRevision(stale.key) eq revision }
                    then { put(key = FENCED.bytes, value = "2".bytes) }
                }
                late.isSucceeded shouldBe false
            }
        }

        test("that is not held fences nothing") {
            withEtcd { _, client ->
                val mutex = client.session(this).mutex(LOCK)
                val failure = shouldThrow<CoordinationException> {
                    client.kv.txn {
                        whenever { isHeld(mutex) }
                        then { put(key = FENCED.bytes, value = "1".bytes) }
                    }
                }
                failure.failure shouldBe CoordinationFailure.NotHeld
                client.countOf(FENCED) shouldBe 0L
            }
        }

        test("leaves the waiting contender of its session in place when a try fails") {
            withEtcd { _, client ->
                val (first, second) = client.sessions(this, count = 2)
                first.mutex(LOCK).lock()
                val waiting = async(start = CoroutineStart.UNDISPATCHED) { second.mutex(LOCK).lock() }
                delay(SETTLE)
                second.mutex(LOCK).tryLock() shouldBe false
                client.countOf(LOCK) shouldBe 2L
                waiting.cancel()
            }
        }

        test("is released by withLock even when the work fails") {
            withEtcd { _, client ->
                val session = client.session(this)
                val mutex = session.mutex(LOCK)
                shouldThrow<IllegalStateException> { mutex.withLock { error("failed") } }
                mutex.isHeld shouldBe false
                mutex.withLock { client.countOf(LOCK) } shouldBe 1L
                client.countOf(LOCK) shouldBe 0L
            }
        }

        test("withdraws a contender whose wait is cancelled") {
            withEtcd { _, client ->
                val (first, second) = client.sessions(this, count = 2)
                first.mutex(LOCK).lock()
                withTimeoutOrNull(SETTLE) { second.mutex(LOCK).lock() } shouldBe null
                client.countOf(LOCK) shouldBe 1L
            }
        }

        test("fails a contender whose session expired while it waited") {
            withEtcd { _, client ->
                val (first, second) = client.sessions(this, count = 2)
                val holder = first.mutex(LOCK)
                holder.lock()
                val acquired = async(start = CoroutineStart.UNDISPATCHED) {
                    shouldThrow<CoordinationException> { second.mutex(LOCK).lock() }
                }
                delay(SETTLE)
                client.leases.revoke(second.lease)
                holder.unlock()
                acquired.await().failure shouldBe CoordinationFailure.SessionExpired
            }
        }

        test("is taken at once when it is free, also by a second instance of the holding session") {
            withEtcd { _, client ->
                val session = client.session(this)
                val mutex = session.mutex(LOCK)
                mutex.tryLock() shouldBe true
                session.mutex(LOCK).tryLock() shouldBe true
                mutex.unlock()
            }
        }

        test("needs a name of bounded length") {
            withEtcd { _, client ->
                val session = client.session(this)
                shouldThrow<IllegalArgumentException> { session.mutex("") }
                shouldThrow<IllegalArgumentException> { session.mutex("x".repeat(4097)) }
            }
        }
    }

    context("a read-write mutex") {
        test("lets readers share it and a writer wait for them") {
            withEtcd { _, client ->
                val (first, second, third) = client.sessions(this, count = 3)
                val reader = first.readWriteMutex(LOCK)
                val other = second.readWriteMutex(LOCK)
                val writer = third.readWriteMutex(LOCK)
                reader.readLock()
                other.readLock()
                reader.revision shouldBeGreaterThan 0L
                val written = async(start = CoroutineStart.UNDISPATCHED) { writer.writeLock() }
                delay(SETTLE)
                written.isCompleted shouldBe false
                reader.unlock()
                other.unlock()
                written.await()
                val read = async(start = CoroutineStart.UNDISPATCHED) { reader.readLock() }
                delay(SETTLE)
                read.isCompleted shouldBe false
                writer.unlock()
                read.await()
                reader.unlock()
                reader.unlock()
                reader.toString() shouldContain "revision=0"
            }
        }

        test("holds one lock at a time and fails a reader whose session expired while it waited") {
            withEtcd { _, client ->
                val (first, second) = client.sessions(this, count = 2)
                val writer = first.readWriteMutex(LOCK)
                writer.writeLock()
                shouldThrow<IllegalStateException> { writer.readLock() }
                val reader = async(start = CoroutineStart.UNDISPATCHED) {
                    shouldThrow<CoordinationException> { second.readWriteMutex(LOCK).readLock() }
                }
                delay(SETTLE)
                client.leases.revoke(second.lease)
                writer.unlock()
                reader.await().failure shouldBe CoordinationFailure.SessionExpired
            }
        }

        test("withdraws a reader whose wait is cancelled") {
            withEtcd { _, client ->
                val (first, second) = client.sessions(this, count = 2)
                first.readWriteMutex(LOCK).writeLock()
                withTimeoutOrNull(SETTLE) { second.readWriteMutex(LOCK).readLock() } shouldBe null
                client.countOf(LOCK) shouldBe 1L
            }
        }
    }
})
