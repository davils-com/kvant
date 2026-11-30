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
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.sync.fixture.bytes
import com.davils.kvant.sync.fixture.text
import com.davils.kvant.sync.fixture.withClients
import com.davils.kvant.sync.fixture.write
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlin.time.Duration.Companion.milliseconds

private const val PREFIX: String = "/m/"
private const val FIRST: String = "${PREFIX}a"

private fun shown(event: MirrorEvent): String = when (event) {
    is MirrorEvent.Loaded -> "loaded ${event.kv.key.text}"
    is MirrorEvent.Synced -> "synced"
    is MirrorEvent.Changed -> "${event.event.type} ${event.event.kv.key.text}"
}

class MirrorTest : FunSpec({
    test("a mirror loads the snapshot in pages, then follows every change") {
        withClients(count = 1) { (client) ->
            listOf("a", "b", "c", "d", "e").forEach { name -> client.write("$PREFIX$name" to name) }
            client.write("/other" to "x")
            val mirrored = async(start = CoroutineStart.UNDISPATCHED) {
                val events = client.mirror(PREFIX.bytes) { pageSize = 2 }
                val taken = events.take(8).toList()
                taken.map(::shown)
            }
            delay(300.milliseconds)
            client.write("${PREFIX}f" to "f")
            client.kv.delete(FIRST.bytes)
            mirrored.await() shouldContainExactly listOf(
                "loaded /m/a",
                "loaded /m/b",
                "loaded /m/c",
                "loaded /m/d",
                "loaded /m/e",
                "synced",
                "PUT /m/f",
                "DELETE /m/a",
            )
        }
    }

    test("a mirror at a revision replays the changes since then with their previous values") {
        withClients(count = 1) { (client) ->
            val first = client.write(FIRST to "1")
            client.write(FIRST to "2")
            val events = client.mirror(PREFIX.bytes) {
                revision = first
                isPreviousReturned = true
            }
            val taken = events.take(3).toList()
            taken[1] shouldBe MirrorEvent.Synced(first)
            val change = taken[2] as MirrorEvent.Changed
            val previous = change.event.previous
            previous?.run { value.text } shouldBe "1"
        }
    }

    test("a mirror of a compacted revision fails") {
        withClients(count = 1) { (client) ->
            val first = client.write(FIRST to "1")
            val second = client.write(FIRST to "2")
            client.kv.compact(second)
            shouldThrow<EtcdException> { client.mirror(PREFIX.bytes) { revision = first }.toList() }
        }
    }

    test("a mirror refuses an empty prefix and settings out of bounds") {
        withClients(count = 1) { (client) ->
            shouldThrow<IllegalArgumentException> { client.mirror("".bytes) }
            val failure = shouldThrow<ValidationException> {
                client.mirror(PREFIX.bytes) {
                    pageSize = 0
                    revision = -1L
                }
            }
            failure.report.violations.size shouldBe 2
            val defaults = MirrorBuilder().build()
            defaults.toString() shouldContain "pageSize="
            shouldThrow<ValidationException> { client.mirror(PREFIX.bytes) { pageSize = Int.MAX_VALUE } }
        }
    }

    test("the events of a mirror compare by their content") {
        withClients(count = 1) { (client) ->
            client.write(FIRST to "1")
            val mirrored = client.mirror(PREFIX.bytes)
            val first = mirrored.take(1).toList()
            val loaded = first.single() as MirrorEvent.Loaded
            loaded shouldBe MirrorEvent.Loaded(loaded.kv)
            loaded.hashCode() shouldBe loaded.kv.hashCode()
            loaded shouldNotBe MirrorEvent.Synced(1L)
            loaded.toString() shouldContain "Loaded("
            MirrorEvent.Synced(1L).hashCode() shouldBe 1L.hashCode()
            MirrorEvent.Synced(1L).toString() shouldBe "Synced(revision=1)"
            MirrorEvent.Synced(1L) shouldNotBe MirrorEvent.Synced(2L)
            MirrorEvent.Synced(1L).equals("text") shouldBe false
            val revision = client.write("${PREFIX}b" to "2")
            val events = client.mirror(PREFIX.bytes) { this.revision = revision - 1 }
            val taken = events.take(3).toList()
            val changed = taken.last() as MirrorEvent.Changed
            changed shouldBe MirrorEvent.Changed(changed.event)
            changed.hashCode() shouldBe changed.event.hashCode()
            changed shouldNotBe loaded
            changed.toString() shouldContain "Changed("
        }
    }
})
