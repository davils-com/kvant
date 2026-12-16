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
import com.davils.kore.kheck.LoggerName
import com.davils.kore.kheck.record.LogValue
import com.davils.kvant.concurrency.fixture.bytes
import com.davils.kvant.concurrency.fixture.countOf
import com.davils.kvant.concurrency.fixture.withEtcd
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.testing.RecordingLogger
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class SessionTest : FunSpec({
    test("a session keeps its lease alive and revokes it when it closes") {
        withEtcd { _, client ->
            val session = client.session(this) { ttl = 2.seconds }
            client.kv.put(key = "/s".bytes, value = "1".bytes) { lease = session.lease }
            delay(3.seconds)
            client.leases.timeToLive(session.lease).isExpired shouldBe false
            session.isDone shouldBe false
            session.toString() shouldContain "lease=${session.lease}"
            session.close()
            session.close()
            session.isDone shouldBe true
            client.countOf("/s") shouldBe 0L
        }
    }

    test("a session is done when its lease is lost") {
        withEtcd { _, client ->
            val session = client.session(this)
            client.leases.revoke(session.lease)
            session.awaitDone()
            session.isDone shouldBe true
            session.close()
        }
    }

    test("an orphaned session leaves its lease to expire") {
        withEtcd { _, client ->
            val session = client.session(this) { closeTimeout = 100.milliseconds }
            session.orphan()
            session.awaitDone()
            client.leases.timeToLive(session.lease).isExpired shouldBe false
            client.leases.revoke(session.lease)
        }
    }

    test("a session takes over a lease it is given") {
        withEtcd { _, client ->
            val granted = client.leases.grant(30.seconds)
            val session = client.session(this) { lease = granted.id }
            session.lease shouldBe granted.id
            session.close()
            client.leases.timeToLive(granted.id).isExpired shouldBe true
        }
    }

    test("a session refuses settings out of bounds") {
        withEtcd { _, client ->
            val failure = shouldThrow<ValidationException> {
                client.session(this) {
                    ttl = 1.seconds
                    closeTimeout = 0.seconds
                    lease = -1L
                }
            }
            failure.report.violations.size shouldBe 3
            val above = shouldThrow<ValidationException> {
                client.session(this) {
                    ttl = SessionBuilder.MAX_TTL + 1.seconds
                    closeTimeout = SessionBuilder.MAX_CLOSE_TIMEOUT + 1.seconds
                }
            }
            above.report.violations.size shouldBe 2
            val defaults = SessionBuilder().build()
            defaults.toString() shouldContain "ttl=${SessionBuilder.DEFAULT_TTL}"
        }
    }

    test("a coordination failure is shown by its reason") {
        FAILURES.map(Any::toString).forEach { text -> text.isNotEmpty() shouldBe true }
        CoordinationException(CoordinationFailure.NotLeader).message shouldBe "the campaign is not the leader"
    }

    test("a session logs its opening, the loss of its lease and its closing below kvant.concurrency.session") {
        val logger = RecordingLogger()
        withEtcd(configure = { this.logger = logger }) { _, client ->
            val kept = client.session(this) { ttl = 2.seconds }
            kept.close()
            val lost = client.session(this)
            client.leases.revoke(lost.lease)
            lost.awaitDone()
            val records = logger.records.filter { record -> record.logger == LoggerName("kvant.concurrency.session") }
            records.map { record -> record.message } shouldContainExactly listOf(
                "A session was opened",
                "A session was closed and its lease revoked",
                "A session was opened",
                "A session ended because the keepalive of its lease failed",
            )
            val ended = records.last()
            ended.fields["lease"] shouldBe LogValue.Text(lost.lease.toString(radix = 16))
            ended.event.cause.shouldBeInstanceOf<EtcdException>()
        }
    }
})

private val FAILURES: List<CoordinationFailure> = listOf(
    CoordinationFailure.SessionExpired,
    CoordinationFailure.NotLeader,
    CoordinationFailure.AttemptsExhausted,
)
