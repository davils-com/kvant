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

import com.davils.kore.core.validation.report.ValidationException
import com.davils.kvant.concurrency.fixture.bytes
import com.davils.kvant.concurrency.fixture.text
import com.davils.kvant.concurrency.fixture.valueOf
import com.davils.kvant.concurrency.fixture.withEtcd
import com.davils.kvant.concurrency.fixture.write
import com.davils.kvant.concurrency.stm.Isolation
import com.davils.kvant.concurrency.stm.StmBuilder
import com.davils.kvant.concurrency.stm.stm
import com.davils.kvant.core.EtcdClient
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

private const val A: String = "/a"
private const val CHANGED: String = "changed"

private class Moved(val attempts: Int, val value: String)

private suspend fun movedWith(client: EtcdClient, level: Isolation): Moved {
    var attempts = 0
    val moved = client.stm({ isolation = level }) {
        attempts += 1
        val value = get("/a".bytes)?.text.orEmpty()
        if (attempts == 1) client.write(A to CHANGED)
        put(key = "/b".bytes, value = value.bytes)
        value
    }
    return Moved(attempts, moved)
}

private suspend fun attemptsOfRepeatedRead(client: EtcdClient): Int {
    var attempts = 0
    client.stm({ isolation = Isolation.REPEATABLE_READS }) {
        attempts += 1
        get("/a".bytes)
        if (attempts == 1) client.write("/a" to "2")
    }
    return attempts
}

private suspend fun attemptsOfSnapshotWrite(client: EtcdClient): Int {
    var attempts = 0
    client.stm {
        attempts += 1
        get("/a".bytes)
        if (attempts == 1) client.write("/c" to CHANGED)
        put(key = "/c".bytes, value = "mine".bytes)
    }
    return attempts
}

class StmTest : FunSpec({
    context("a transaction whose read changed meanwhile") {
        withData(
            mapOf(
                "runs again when it is serializable on a snapshot" to (Isolation.SERIALIZABLE_SNAPSHOT to 2),
                "runs again when it is serializable" to (Isolation.SERIALIZABLE to 2),
                "runs again when its reads repeat" to (Isolation.REPEATABLE_READS to 2),
                "commits at once when it reads committed values" to (Isolation.READ_COMMITTED to 1),
            ),
        ) { (level, expected) ->
            withEtcd { _, client ->
                client.write("/a" to "1")
                val moved = movedWith(client, level)
                moved.attempts shouldBe expected
                client.valueOf("/b") shouldBe moved.value
            }
        }
    }

    test("a transaction of repeatable reads that only reads runs again when a read changed meanwhile") {
        withEtcd { _, client ->
            client.write("/a" to "1")
            attemptsOfRepeatedRead(client) shouldBe 2
        }
    }

    test("a snapshot transaction runs again when a key it writes changed meanwhile") {
        withEtcd { _, client ->
            client.write("/a" to "1")
            attemptsOfSnapshotWrite(client) shouldBe 2
        }
    }

    test("a transaction sees its own writes and deletes") {
        withEtcd { _, client ->
            client.write("/d" to "1")
            val seen = client.stm({ prefetch("/d".bytes, "/e".bytes) }) {
                val revision = modRevision("/d".bytes)
                delete("/d".bytes)
                put(key = "/e".bytes, value = "2".bytes, lease = 0L)
                listOf(revision > 0L, get("/d".bytes) == null, get("/e".bytes)?.text == "2")
            }
            seen shouldBe listOf(true, true, true)
            client.kv.get("/d".bytes).count shouldBe 0L
            client.stm { get("/e".bytes)?.text } shouldBe "2"
        }
    }

    test("a snapshot transaction that only writes commits at once") {
        withEtcd { _, client ->
            client.write("/w" to "old")
            client.stm { put(key = "/w".bytes, value = "new".bytes) }
            client.valueOf("/w") shouldBe "new"
        }
    }

    test("a transaction gives up when every attempt conflicts") {
        withEtcd { _, client ->
            client.write("/a" to "1")
            val failure = shouldThrow<CoordinationException> {
                client.stm({ maxAttempts = 1 }) {
                    get("/a".bytes)
                    client.write(A to CHANGED)
                    put(key = "/a".bytes, value = "mine".bytes)
                }
            }
            failure.failure shouldBe CoordinationFailure.AttemptsExhausted
        }
    }

    test("a transaction refuses settings out of bounds") {
        withEtcd { _, client ->
            val failure = shouldThrow<ValidationException> {
                client.stm({
                    maxAttempts = 0
                    prefetch(*Array(StmBuilder.MAX_PREFETCH + 1) { index -> "/$index".bytes })
                }) { }
            }
            failure.report.violations.size shouldBe 2
            shouldThrow<ValidationException> { client.stm({ maxAttempts = StmBuilder.MAX_ATTEMPTS + 1 }) { } }
            val defaults = StmBuilder().build()
            defaults.toString() shouldContain "SERIALIZABLE_SNAPSHOT"
        }
    }
})
