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

package com.davils.kvant.sync

import com.davils.kore.core.validation.report.ValidationException
import com.davils.kvant.sync.fixture.RotatingStore
import com.davils.kvant.sync.fixture.bytes
import com.davils.kvant.sync.fixture.withClients
import com.davils.kvant.sync.fixture.write
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.flow.toList

class OrderingTest : FunSpec({
    test("a read that goes back in time runs again until it reaches a member that is up to date") {
        withClients(count = 2) { (current, lagging) ->
            repeat(5) { index -> current.write("/k" to "$index") }
            val store = RotatingStore(
                writer = current.kv,
                readers = listOf(current.kv, lagging.kv, current.kv),
            ).ordered()
            store.put(key = "/k".bytes, value = "new".bytes)
            store.get("/k".bytes).count shouldBe 1L
            store.get("/k".bytes).count shouldBe 1L
            store.toString() shouldContain "newest="
        }
    }

    test("a read that keeps going back in time fails") {
        withClients(count = 2) { (current, lagging) ->
            repeat(5) { index -> current.write("/k" to "$index") }
            val store = RotatingStore(writer = current.kv, readers = listOf(lagging.kv)).ordered { maxAttempts = 2 }
            val written = store.txn { then { put(key = "/k".bytes, value = "new".bytes) } }
            val failure = shouldThrow<OrderViolationException> { store.get("/k".bytes) }
            failure.seen shouldBe written.header.revision
            failure.answered shouldBe 1L
            failure.message shouldContain "revision 1"
        }
    }

    test("writes raise the revision the guard has seen and listings pass through") {
        withClients(count = 1) { (client) ->
            val store = client.kv.ordered()
            store.put(key = "/a".bytes, value = "1".bytes)
            store.delete("/a".bytes)
            val compacted = store.compact(client.write("/b" to "2"))
            store.get("/b".bytes).header.revision shouldBe compacted.revision
            store.list("/".bytes).toList().size shouldBe 1
        }
    }

    test("the guard refuses attempts out of bounds") {
        withClients(count = 1) { (client) ->
            shouldThrow<ValidationException> { client.kv.ordered { maxAttempts = 0 } }
            shouldThrow<ValidationException> { client.kv.ordered { maxAttempts = OrderingBuilder.MAX_ATTEMPTS + 1 } }
            val defaults = OrderingBuilder().build()
            defaults.toString() shouldContain "maxAttempts=3"
        }
    }
})
