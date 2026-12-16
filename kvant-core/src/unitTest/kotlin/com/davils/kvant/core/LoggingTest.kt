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

@file:OptIn(DavilsInternal::class)

package com.davils.kvant.core

import com.davils.kontinuity.core.backoff.fixed
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.failure.attempted
import com.davils.kore.kheck.LogLevel
import com.davils.kore.kheck.LoggerName
import com.davils.krypt.core.SecretText
import com.davils.kvant.core.auth.PermissionType
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.StatusCode
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.fixture.messages
import com.davils.kvant.core.fixture.nextRevision
import com.davils.kvant.core.fixture.numberOf
import com.davils.kvant.core.fixture.recordOf
import com.davils.kvant.core.fixture.shown
import com.davils.kvant.core.fixture.textOf
import com.davils.kvant.core.fixture.withEtcd
import com.davils.kvant.core.fixture.write
import com.davils.kvant.core.protocol.schema.KvService
import com.davils.kvant.testing.RecordingLogger
import com.davils.kvant.testing.TestEtcdBuilder
import com.davils.kvant.testing.testEtcd
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainInOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val RANGE: String = KvService.RANGE.fullName
private val PUT: String = KvService.PUT.fullName
private val CLIENT_LOGGER: LoggerName = LoggerName("kvant.core.client")
private const val CONNECTED: String = "Connected to a member of etcd"
private const val WAIT_STEPS: Int = 50
private const val ROOT: String = "root"
private const val USER: String = "ursula"
private const val PASSWORD: String = "ursula-secret"
private const val SECRET_KEY: String = "/secret-key"
private const val ENDPOINTS_CHANGED: String = "The endpoints of the client changed"

private suspend fun awaitMessage(logger: RecordingLogger, message: String) {
    var waited = 0
    while (message !in logger.messages && waited < WAIT_STEPS) {
        delay(100.milliseconds)
        waited += 1
    }
}

class LoggingTest : FunSpec({
    context("a client logs") {
        test("its connection to a member and the leader it learns below kvant.core.client") {
            val logger = RecordingLogger()
            withEtcd(configure = { this.logger = logger }) { etcd, client ->
                client.kv.get("/a".bytes)
                val connected = logger.recordOf(CONNECTED)
                connected.logger shouldBe CLIENT_LOGGER
                connected.level shouldBe LogLevel.Info
                connected.textOf("client") shouldBe client.configuration.name
                connected.textOf("endpoint") shouldBe etcd.members
                    .first()
                    .endpoint
                    .toString()
                connected.textOf("version") shouldBe TestEtcdBuilder.DEFAULT_VERSION
                val leader = logger.recordOf("The leader of etcd changed")
                leader.textOf("previous") shouldBe "0"
            }
        }

        test("a member it refuses") {
            val logger = RecordingLogger()
            withEtcd(options = { version = "3.4.27" }, configure = {
                this.logger = logger
                timeouts {
                    connect = 300.milliseconds
                    call = 1.seconds
                }
                resilience { retry { maxAttempts = 1 } }
            }) { _, client ->
                shouldThrow<EtcdException> { client.kv.get("/v".bytes) }
                logger.recordOf("Refused a member of etcd").level shouldBe LogLevel.Warn
            }
        }

        test("its endpoints when they change") {
            val logger = RecordingLogger()
            testEtcd { members = 3 }.use { etcd ->
                coroutineScope {
                    val client = etcd.client(this, reached = etcd.members.take(1), syncInterval = 1.seconds) {
                        this.logger = logger
                    }
                    client.use {
                        awaitMessage(logger, ENDPOINTS_CHANGED)
                        logger.recordOf(ENDPOINTS_CHANGED).numberOf("endpoints") shouldBe 3L
                    }
                }
            }
        }

        test("the breaker of a member that opens and closes again") {
            val logger = RecordingLogger()
            withEtcd(configure = {
                this.logger = logger
                timeouts { call = 1.seconds }
                resilience {
                    circuitBreaker {
                        minimumNumberOfCalls = 2
                        permittedCallsInHalfOpenState = 1
                        waitInOpenState = fixed(100.milliseconds)
                    }
                }
            }) { etcd, client ->
                etcd.faults.failTransport(StatusCode.UNAVAILABLE, times = 2, method = RANGE)
                repeat(2) { attempted { client.kv.get("/e".bytes) } }
                logger.messages shouldContain "The breaker of a member of etcd opened"
                delay(200.milliseconds)
                client.kv.get("/e".bytes).count shouldBe 0L
                logger.messages shouldContainInOrder listOf(
                    "The breaker of a member of etcd opened",
                    "The breaker of a member of etcd closed",
                )
            }
        }

        test("a call that failed after its retries and a write whose outcome is unknown") {
            val logger = RecordingLogger()
            withEtcd(configure = {
                this.logger = logger
                resilience { retry { maxAttempts = 2 } }
            }) { etcd, client ->
                etcd.faults.failTransport(StatusCode.UNAVAILABLE, times = 2, method = RANGE)
                shouldThrow<EtcdException> { client.kv.get("/r".bytes) }
                val exhausted = logger.recordOf("A call to etcd failed after its retries")
                exhausted.textOf("method") shouldBe RANGE
                exhausted.numberOf("attempts") shouldBe 2L
                etcd.faults.failTransport(StatusCode.UNAVAILABLE, times = 1, method = PUT)
                shouldThrow<EtcdException> { client.kv.put(key = "/w".bytes, value = "1".bytes) }
                logger
                    .recordOf("A write to etcd may have been applied, its outcome is unknown")
                    .textOf("code") shouldBe "UNAVAILABLE"
            }
        }

        test("a member that answers while etcd elects a leader") {
            val logger = RecordingLogger()
            withEtcd(configure = { this.logger = logger }) { etcd, client ->
                etcd.faults.loseLeader()
                attempted { client.kv.get("/e".bytes) }
                etcd.faults.electLeader()
                val electing = logger.recordOf("A member of etcd answered while the cluster elects a leader")
                electing.level shouldBe LogLevel.Debug
                electing.textOf("error") shouldBe "NO_LEADER"
            }
        }

        test("a watch whose revision was compacted and a watch stream it opens again") {
            val logger = RecordingLogger()
            withEtcd(options = { members = 2 }, configure = { this.logger = logger }) { etcd, client ->
                val start = client.kv.nextRevision()
                val watched = async(start = CoroutineStart.UNDISPATCHED) {
                    val changes = client.watcher.watch("/r".bytes) { startRevision = start }
                    changes.take(2).toList()
                }
                client.kv.write("/r" to "1")
                delay(300.milliseconds)
                etcd.faults.breakStreams()
                client.kv.write("/r" to "2")
                watched.await()
                logger.recordOf("The watch stream was opened again").numberOf("watches") shouldBe 1L
                val second = client.kv.write("/x" to "2")
                client.kv.compact(second)
                shouldThrow<EtcdException> { client.watcher.watch("/x".bytes) { startRevision = start }.first() }
                logger
                    .recordOf("etcd cancelled a watch because its revision was compacted")
                    .numberOf("compactRevision") shouldBe second
            }
        }

        test("a lease it kept alive and lost") {
            val logger = RecordingLogger()
            withEtcd(configure = { this.logger = logger }) { _, client ->
                val lease = client.leases.grant(3.seconds)
                val kept = async(start = CoroutineStart.UNDISPATCHED) {
                    attempted { client.leases.keepAlive(lease.id).toList() }
                }
                delay(300.milliseconds)
                client.leases.revoke(lease.id)
                kept.await()
                logger.recordOf("A lease the client kept alive expired").textOf("lease") shouldBe
                    lease.id.toString(radix = 16)
            }
        }

        test("the steps of its shutdown") {
            val logger = RecordingLogger()
            withEtcd(configure = { this.logger = logger }) { _, client ->
                client.kv.get("/s".bytes)
                client.shutdown()
                val steps = logger.records.filter { record -> record.message == "The client is shutting down" }
                steps.map { record -> record.textOf("phase") } shouldBe listOf("watches", "background", "channels")
                logger.messages.last() shouldBe "The client is closed"
            }
        }

        test("that it is closed") {
            val logger = RecordingLogger()
            withEtcd(configure = { this.logger = logger }) { _, client ->
                client.close()
                logger.messages shouldBe listOf("The client is closed")
            }
        }
    }

    test("a client never logs a key, a value, a user name, a password or a token") {
        val logger = RecordingLogger()
        withEtcd { etcd, admin ->
            admin.auth.users.add(ROOT, SecretText.of("root-secret"))
            admin.auth.roles.add(ROOT)
            admin.auth.users.grantRole(user = ROOT, role = ROOT)
            admin.auth.users.add(USER, SecretText.of(PASSWORD))
            admin.auth.roles.add(USER)
            admin.auth.roles.grantPermission(USER, PermissionType.READWRITE, "/secret".bytes) { prefix() }
            admin.auth.users.grantRole(user = USER, role = USER)
            admin.auth.enable()
            coroutineScope {
                val client = etcd.client(this) {
                    this.logger = logger
                    password(USER, SecretText.of(PASSWORD))
                }
                client.use {
                    client.kv.put(key = SECRET_KEY.bytes, value = "secret-value".bytes)
                    etcd.faults.expireTokens()
                    client.kv.get(SECRET_KEY.bytes).count shouldBe 1L
                    client.shutdown()
                }
            }
        }
        val shown = logger.shown
        logger.messages shouldContain CONNECTED
        listOf(SECRET_KEY, "secret-value", PASSWORD, USER).forEach { secret -> shown shouldNotContain secret }
    }
})
