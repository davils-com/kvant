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

import com.davils.kore.kheck.LoggerName
import com.davils.kvant.concurrency.election.Leader
import com.davils.kvant.concurrency.election.election
import com.davils.kvant.concurrency.fixture.bytes
import com.davils.kvant.concurrency.fixture.countOf
import com.davils.kvant.concurrency.fixture.leaderText
import com.davils.kvant.concurrency.fixture.sessions
import com.davils.kvant.concurrency.fixture.text
import com.davils.kvant.concurrency.fixture.withEtcd
import com.davils.kvant.testing.RecordingLogger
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
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

private const val ELECTION: String = "/elections/a"
private val SETTLE = 300.milliseconds

class ElectionTest : FunSpec({
    test("candidates lead one after another and observers follow every change") {
        withEtcd { _, client ->
            val [first, second] = client.sessions(this, count = 2)
            val leading = first.election(ELECTION)
            val waiting = second.election(ELECTION)
            leading.leader() shouldBe null
            val observed = async(start = CoroutineStart.UNDISPATCHED) {
                val leaders = waiting.observe()
                val taken = leaders.take(3).toList()
                taken.map { leader -> leader.value.text }
            }
            delay(SETTLE)
            leading.campaign("a".bytes)
            leading.isLeader shouldBe true
            val campaign = async(start = CoroutineStart.UNDISPATCHED) { waiting.campaign("b".bytes) }
            delay(SETTLE)
            campaign.isCompleted shouldBe false
            leading.proclaim("a2".bytes)
            leading.leaderText() shouldBe "a2"
            delay(SETTLE)
            leading.proclaim("a2".bytes)
            delay(SETTLE)
            leading.resign()
            leading.resign()
            campaign.await()
            observed.await() shouldContainExactly listOf("a", "a2", "b")
            waiting.toString() shouldContain "isLeader=true"
        }
    }

    test("a candidate that does not lead cannot proclaim") {
        withEtcd { _, client ->
            val [first, second] = client.sessions(this, count = 2)
            val election = first.election(ELECTION)
            shouldThrow<CoordinationException> { election.proclaim("x".bytes) }.failure shouldBe
                CoordinationFailure.NotLeader
            election.campaign("a".bytes)
            first.close()
            second.election(ELECTION).campaign("b".bytes)
            shouldThrow<CoordinationException> { election.proclaim("x".bytes) }.failure shouldBe
                CoordinationFailure.NotLeader
            election.isLeader shouldBe false
        }
    }

    test("a candidate whose session expired while it waited does not lead") {
        withEtcd { _, client ->
            val [first, second] = client.sessions(this, count = 2)
            first.election(ELECTION).campaign("a".bytes)
            val campaign = async(start = CoroutineStart.UNDISPATCHED) {
                shouldThrow<CoordinationException> { second.election(ELECTION).campaign("b".bytes) }
            }
            delay(SETTLE)
            client.leases.revoke(second.lease)
            first.close()
            campaign.await().failure shouldBe CoordinationFailure.SessionExpired
        }
    }

    test("a candidate that campaigns again with another value proclaims it") {
        withEtcd { _, client ->
            val session = client.session(this)
            session.election(ELECTION).campaign("a".bytes)
            val again = session.election(ELECTION)
            again.campaign("b".bytes)
            again.leaderText() shouldBe "b"
            session.election(ELECTION).campaign("b".bytes)
            again.leaderText() shouldBe "b"
        }
    }

    test("a cancelled campaign withdraws the candidate") {
        withEtcd { _, client ->
            val [first, second] = client.sessions(this, count = 2)
            first.election(ELECTION).campaign("a".bytes)
            withTimeoutOrNull(SETTLE) { second.election(ELECTION).campaign("b".bytes) } shouldBe null
            client.countOf(ELECTION) shouldBe 1L
        }
    }

    test("a leader compares every property and shows no content") {
        val leader = Leader(key = "k".bytes, value = "v".bytes, revision = 1L)
        leader shouldBe Leader(key = "k".bytes, value = "v".bytes, revision = 1L)
        leader.hashCode() shouldBe Leader(key = "k".bytes, value = "v".bytes, revision = 1L).hashCode()
        leader shouldNotBe Leader(key = "o".bytes, value = "v".bytes, revision = 1L)
        leader shouldNotBe Leader(key = "k".bytes, value = "o".bytes, revision = 1L)
        leader shouldNotBe Leader(key = "k".bytes, value = "v".bytes, revision = 2L)
        leader.equals("text") shouldBe false
        leader.toString() shouldContain "value=<1 bytes>"
    }

    test("a candidate logs that it leads and that it resigned below kvant.concurrency.election") {
        val logger = RecordingLogger()
        withEtcd(configure = { this.logger = logger }) { _, client ->
            val session = client.session(this)
            val election = session.election("/logged")
            election.campaign("a".bytes)
            election.resign()
            val records = logger.records.filter { record -> record.logger == LoggerName("kvant.concurrency.election") }
            records.map { record -> record.message } shouldContainExactly listOf(
                "A candidate became the leader of an election",
                "The leader of an election resigned",
            )
            session.close()
        }
    }
})
