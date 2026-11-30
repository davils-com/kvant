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

import com.davils.kollect.core.health.HealthStatus
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.krypt.core.SecretText
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.failure.StatusCode
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.fixture.countOf
import com.davils.kvant.core.fixture.eventsOf
import com.davils.kvant.core.fixture.onlyValue
import com.davils.kvant.core.fixture.renewals
import com.davils.kvant.core.fixture.text
import com.davils.kvant.core.fixture.withEtcd
import com.davils.kvant.core.fixture.write
import com.davils.kvant.core.kv.ListBuilder
import com.davils.kvant.core.protocol.schema.AuthService
import com.davils.kvant.core.protocol.schema.KvService
import com.davils.kvant.core.protocol.schema.LeaseService
import com.davils.kvant.core.protocol.schema.MaintenanceService
import com.davils.kvant.core.protocol.schema.WatchService
import com.davils.kvant.core.watch.WatchResponse
import com.davils.kvant.core.watch.Watcher
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val SETTLE = 300.milliseconds
private val RANGE: String = KvService.RANGE.fullName
private val PUT: String = KvService.PUT.fullName
private val WATCH: String = WatchService.WATCH.fullName
private val KEEP_ALIVE: String = LeaseService.LEASE_KEEP_ALIVE.fullName
private const val KEY: String = "/e"
private const val GUEST: String = "guest"
private val SNAPSHOT: String = MaintenanceService.SNAPSHOT.fullName
private val STATUS: String = MaintenanceService.STATUS.fullName
private val AUTHENTICATE: String = AuthService.AUTHENTICATE.fullName
private val WATCH_RETRY = 4.seconds

private suspend fun EtcdClient.enableAuthentication() {
    auth.users.add("root", SecretText.of("root"))
    auth.roles.add("root")
    auth.users.grantRole(user = "root", role = "root")
    auth.enable()
}

class EdgeCaseTest : FunSpec({
    context("a watch") {
        test("assembles fragments into one response") {
            withEtcd { etcd, client ->
                etcd.faults.fragmentWatches(1)
                val start = client.kv.write("/start" to "0") + 1
                val watched = async(start = CoroutineStart.UNDISPATCHED) {
                    client.watcher.responsesOf3(start)
                }
                delay(SETTLE)
                client.kv.txn {
                    then {
                        put(key = "/f/1".bytes, value = "1".bytes)
                        put(key = "/f/2".bytes, value = "2".bytes)
                        put(key = "/f/3".bytes, value = "3".bytes)
                    }
                }
                val response = watched.await().single()
                response.events.size shouldBe 3
            }
        }

        test("refuses a response assembled beyond its limit") {
            withEtcd(configure = { limits { maxFragmentEvents = 2 } }) { etcd, client ->
                etcd.faults.fragmentWatches(1)
                val start = client.kv.write("/start" to "0") + 1
                val watched = async(start = CoroutineStart.UNDISPATCHED) {
                    shouldThrow<EtcdException> { client.watcher.responsesOf3(start) }
                }
                delay(SETTLE)
                client.kv.txn {
                    then {
                        put(key = "/f/1".bytes, value = "1".bytes)
                        put(key = "/f/2".bytes, value = "2".bytes)
                        put(key = "/f/3".bytes, value = "3".bytes)
                    }
                }
                watched.await().failure shouldBe EtcdFailure.Malformed
            }
        }

        test("drops events it delivered already") {
            withEtcd { etcd, client ->
                val first = client.kv.write(KEY to "1")
                client.kv.write(KEY to "2")
                etcd.faults.replayEarlier()
                val events = client.watcher.eventsOf(KEY, count = 1) { startRevision = first + 1 }
                events.onlyValue shouldBe "2"
            }
        }

        test("fails when the stream is refused for good and reconnects when the token is stale") {
            withEtcd { etcd, client ->
                etcd.faults.fail(ServerError.PERMISSION_DENIED, method = WATCH)
                val denied = shouldThrow<EtcdException> { client.watcher.eventsOf(KEY, count = 1) }
                (denied.failure as EtcdFailure.Server).error shouldBe ServerError.PERMISSION_DENIED
                etcd.faults.fail(ServerError.INVALID_AUTH_TOKEN, method = WATCH)
                val watched = async(start = CoroutineStart.UNDISPATCHED) { client.watcher.eventsOf(KEY, count = 1) }
                delay(1.seconds)
                client.kv.write(KEY to "1")
                watched.await().onlyValue shouldBe "1"
            }
        }

        test("is cancelled with the reason etcd gives") {
            withEtcd { etcd, admin ->
                admin.auth.users.add("root", SecretText.of("root"))
                admin.auth.roles.add("root")
                admin.auth.users.grantRole(user = "root", role = "root")
                admin.auth.users.add(GUEST, SecretText.of(GUEST))
                admin.auth.enable()
                coroutineScope {
                    etcd.client(this) { password(GUEST, SecretText.of(GUEST)) }.use { guest ->
                        val failure = shouldThrow<EtcdException> { guest.watcher.eventsOf(KEY, count = 1) }
                        (failure.failure as EtcdFailure.Server).error shouldBe ServerError.PERMISSION_DENIED
                    }
                }
            }
        }
    }

    context("an answer") {
        test("that cannot be read fails a read and leaves a write unknown") {
            withEtcd { etcd, client ->
                etcd.faults.corrupt(RANGE)
                shouldThrow<EtcdException> { client.kv.countOf(KEY) }.failure shouldBe EtcdFailure.Malformed
                etcd.faults.corrupt(PUT)
                val write = shouldThrow<EtcdException> { client.kv.write(KEY to "1") }
                write.failure.shouldBeInstanceOf<EtcdFailure.OutcomeUnknown>()
            }
        }

        test("that never comes runs into the deadline") {
            withEtcd(configure = { timeouts { call = 500.milliseconds } }) { etcd, client ->
                client.kv.countOf(KEY)
                etcd.faults.hang(RANGE)
                shouldThrow<EtcdException> { client.kv.countOf(KEY) }.failure shouldBe EtcdFailure.DeadlineExceeded
                etcd.faults.hang(PUT)
                val write = shouldThrow<EtcdException> { client.kv.write(KEY to "1") }
                write.failure shouldBe EtcdFailure.OutcomeUnknown(StatusCode.DEADLINE_EXCEEDED)
            }
        }

        test("of a method the server does not offer fails a write without an unknown outcome") {
            withEtcd { etcd, client ->
                etcd.faults.failTransport(StatusCode.UNIMPLEMENTED, method = PUT)
                val write = shouldThrow<EtcdException> { client.kv.write(KEY to "1") }
                write.failure shouldBe EtcdFailure.Transport(StatusCode.UNIMPLEMENTED)
            }
        }
    }

    context("a keepalive") {
        test("fails when etcd refuses its stream for good") {
            withEtcd { etcd, client ->
                val lease = client.leases.grant(3.seconds)
                etcd.faults.fail(ServerError.PERMISSION_DENIED, method = KEEP_ALIVE)
                val kept = client.leases.keepAlive(lease.id)
                val failure = shouldThrow<EtcdException> { kept.first() }
                (failure.failure as EtcdFailure.Server).error shouldBe ServerError.PERMISSION_DENIED
            }
        }

        test("reopens its stream with a new token when the token went stale") {
            withEtcd { etcd, admin ->
                admin.enableAuthentication()
                coroutineScope {
                    etcd.client(this) { password("root", SecretText.of("root")) }.use { root ->
                        val lease = root.leases.grant(3.seconds)
                        etcd.faults.expireTokens()
                        root.leases.renewals(lease.id, count = 1).size shouldBe 1
                    }
                }
            }
        }

        test("continues after its stream breaks") {
            withEtcd { etcd, client ->
                val lease = client.leases.grant(3.seconds)
                val leases = client.leases
                val renewals = async(start = CoroutineStart.UNDISPATCHED) { leases.renewals(lease.id, count = 2) }
                delay(SETTLE)
                etcd.faults.breakStreams()
                renewals.await() shouldContainExactly listOf(3.seconds, 3.seconds)
            }
        }

        test("once fails when its stream is refused") {
            withEtcd { etcd, client ->
                val lease = client.leases.grant(3.seconds)
                etcd.faults.fail(ServerError.NO_LEADER, method = KEEP_ALIVE)
                val failure = shouldThrow<EtcdException> { client.leases.keepAliveOnce(lease.id) }
                (failure.failure as EtcdFailure.Server).error shouldBe ServerError.NO_LEADER
                etcd.faults.failTransport(StatusCode.UNAVAILABLE, method = KEEP_ALIVE)
                val lost = shouldThrow<EtcdException> { client.leases.keepAliveOnce(lease.id) }
                lost.failure shouldBe EtcdFailure.Transport(StatusCode.UNAVAILABLE)
            }
        }
    }

    context("a snapshot") {
        test("fails with the status of its stream and stops when it is no longer read") {
            withEtcd { etcd, client ->
                client.kv.write(KEY to "1")
                val snapshot = client.maintenance.snapshot()
                snapshot.first().size shouldBeGreaterThan 0
                etcd.faults.fail(ServerError.NO_LEADER, method = SNAPSHOT)
                val refused = shouldThrow<EtcdException> { client.maintenance.snapshot().toList() }
                (refused.failure as EtcdFailure.Server).error shouldBe ServerError.NO_LEADER
                etcd.faults.failTransport(StatusCode.UNAVAILABLE, method = SNAPSHOT)
                val lost = shouldThrow<EtcdException> { client.maintenance.snapshot().toList() }
                lost.failure shouldBe EtcdFailure.Transport(StatusCode.UNAVAILABLE)
            }
        }

        test("cannot be taken from an endpoint that is not a member") {
            withEtcd(configure = { timeouts { connect = 200.milliseconds } }) { _, client ->
                val stranger = Endpoint.parse("https://stranger:2379")
                val failure = shouldThrow<EtcdException> { client.maintenance.snapshot(stranger).toList() }
                failure.failure shouldBe EtcdFailure.Unreachable
            }
        }
    }

    context("a token") {
        test("that went stale is exchanged again for a watch") {
            withEtcd { etcd, admin ->
                admin.enableAuthentication()
                coroutineScope {
                    etcd.client(this) { password("root", SecretText.of("root")) }.use { root ->
                        root.kv.write(KEY to "0")
                        etcd.faults.fail(ServerError.INVALID_AUTH_TOKEN, method = WATCH)
                        val watched = async(
                            start = CoroutineStart.UNDISPATCHED,
                        ) { root.watcher.eventsOf(KEY, count = 1) }
                        delay(1.seconds)
                        root.kv.write(KEY to "1")
                        watched.await().onlyValue shouldBe "1"
                    }
                }
            }
        }

        test("that cannot be exchanged fails the call") {
            withEtcd { etcd, admin ->
                admin.enableAuthentication()
                coroutineScope {
                    etcd.client(this) { password("root", SecretText.of("wrong")) }.use { intruder ->
                        val failure = shouldThrow<EtcdException> { intruder.kv.countOf(KEY) }
                        (failure.failure as EtcdFailure.Server).error shouldBe ServerError.AUTH_FAILED
                        shouldThrow<EtcdException> { intruder.watcher.eventsOf(KEY, count = 1) }
                        shouldThrow<EtcdException> { intruder.leases.keepAlive(1L).toList() }
                    }
                }
            }
        }

        test("whose exchange fails for now is retried by a watch and a keepalive") {
            withEtcd { etcd, admin ->
                val lease = admin.leases.grant(30.seconds)
                admin.enableAuthentication()
                coroutineScope {
                    etcd.client(this) { password("root", SecretText.of("root")) }.use { root ->
                        etcd.faults.fail(ServerError.NO_LEADER, times = 6, method = AUTHENTICATE)
                        root.leases.renewals(lease.id, count = 1).size shouldBe 1
                    }
                    etcd.client(this) { password("root", SecretText.of("root")) }.use { root ->
                        etcd.faults.fail(ServerError.NO_LEADER, times = 6, method = AUTHENTICATE)
                        val watched = async(
                            start = CoroutineStart.UNDISPATCHED,
                        ) { root.watcher.eventsOf(KEY, count = 1) }
                        delay(WATCH_RETRY)
                        root.kv.write(KEY to "1")
                        watched.await().onlyValue shouldBe "1"
                    }
                }
            }
        }

        test("that expired is renewed when etcd refuses to create a watch with it") {
            withEtcd { etcd, admin ->
                admin.enableAuthentication()
                coroutineScope {
                    etcd.client(this) { password("root", SecretText.of("root")) }.use { root ->
                        val revision = root.kv.write(KEY to "1")
                        etcd.faults.expireTokens()
                        val events = root.watcher.eventsOf(KEY, count = 1) { startRevision = revision }
                        events.onlyValue shouldBe "1"
                    }
                }
            }
        }

        test("that went stale while the member was checked is exchanged again") {
            withEtcd { etcd, admin ->
                admin.enableAuthentication()
                coroutineScope {
                    etcd.client(this) { password("root", SecretText.of("root")) }.use { root ->
                        etcd.faults.fail(ServerError.INVALID_AUTH_TOKEN, method = STATUS)
                        root.kv.write(KEY to "1")
                        root.kv.countOf(KEY) shouldBe 1L
                    }
                }
            }
        }

        test("that went stale without one is retried") {
            withEtcd { etcd, client ->
                etcd.faults.fail(ServerError.INVALID_AUTH_TOKEN, method = STATUS)
                client.kv.countOf(KEY) shouldBe 0L
                etcd.faults.fail(ServerError.INVALID_AUTH_TOKEN, method = RANGE)
                client.kv.countOf(KEY) shouldBe 0L
            }
        }
    }

    context("a call") {
        test("that is cancelled releases its endpoint") {
            withEtcd(configure = { isLeaderRequired = false }) { etcd, client ->
                etcd.faults.hang(RANGE)
                withTimeoutOrNull(SETTLE) { client.kv.countOf(KEY) } shouldBe null
                client.kv.countOf(KEY) shouldBe 0L
            }
        }
    }

    context("a stream that is no longer needed") {
        test("of keepalives is shared and stops after its last subscriber") {
            withEtcd { _, client ->
                val lease = client.leases.grant(3.seconds)
                val first = async(start = CoroutineStart.UNDISPATCHED) { client.leases.renewals(lease.id, count = 1) }
                val second = async(start = CoroutineStart.UNDISPATCHED) { client.leases.renewals(lease.id, count = 2) }
                first.await().size shouldBe 1
                second.await().size shouldBe 2
                delay(1.seconds)
                client.leases.renewals(lease.id, count = 1).size shouldBe 1
            }
        }

        test("of watches keeps serving the watches that remain") {
            withEtcd { _, client ->
                val short = async(start = CoroutineStart.UNDISPATCHED) { client.watcher.eventsOf(KEY, count = 1) }
                val long = async(start = CoroutineStart.UNDISPATCHED) { client.watcher.eventsOf(KEY, count = 2) }
                delay(SETTLE)
                client.kv.write(KEY to "1")
                short.await().size shouldBe 1
                delay(SETTLE)
                client.kv.write(KEY to "2")
                long.await().map { event -> event.kv.value.text } shouldContainExactly listOf("1", "2")
            }
        }

        test("of watches stops after its last watch") {
            withEtcd { _, client ->
                val watched = async(start = CoroutineStart.UNDISPATCHED) { client.watcher.eventsOf(KEY, count = 1) }
                delay(SETTLE)
                client.kv.write(KEY to "1")
                watched.await().size shouldBe 1
                delay(1.seconds)
                val again = async(start = CoroutineStart.UNDISPATCHED) { client.watcher.eventsOf(KEY, count = 1) }
                delay(SETTLE)
                client.kv.write(KEY to "2")
                again.await().onlyValue shouldBe "2"
            }
        }
    }

    context("the health") {
        test("is down while the status cannot be read") {
            withEtcd(configure = { timeouts { call = SETTLE } }) { etcd, client ->
                etcd.faults.fail(ServerError.NO_LEADER, times = Int.MAX_VALUE, method = STATUS)
                client.healthIndicator().check().status shouldBe HealthStatus.Down
            }
        }
    }

    context("a request") {
        test("with negative bounds or a page out of range is refused before it is sent") {
            withEtcd { _, client ->
                val refusals = listOf<suspend () -> Unit>(
                    { client.kv.get(KEY.bytes) { limit = -1L } },
                    { client.kv.get(KEY.bytes) { revision = -1L } },
                    { client.kv.get(KEY.bytes) { minModRevision = -1L } },
                    { client.kv.list(KEY.bytes) { pageSize = 0 }.toList() },
                    { client.kv.list(KEY.bytes) { pageSize = ListBuilder.MAX_PAGE_SIZE + 1 }.toList() },
                    { client.kv.list(KEY.bytes) { revision = -1L }.toList() },
                    { client.leases.grant(1.seconds, id = -1L) },
                    { client.leases.grant((Limits.MAX_LEASE_TTL_SECONDS + 1L).seconds) },
                )
                refusals.forEach { refusal ->
                    shouldThrow<EtcdException> { refusal() }.failure.shouldBeInstanceOf<EtcdFailure.Refused>()
                }
            }
        }
    }

    context("a client") {
        test("without circuit breakers and with a static token works") {
            withEtcd(configure = {
                resilience { circuitBreaker = null }
                token(SecretText.of("static"))
            }) { etcd, client ->
                client.kv.write(KEY to "1")
                client.kv.countOf(KEY) shouldBe 1L
                etcd.faults.failTransport(StatusCode.UNAVAILABLE, method = RANGE)
                client.kv.countOf(KEY) shouldBe 1L
                etcd.faults.hang(RANGE)
                withTimeoutOrNull(SETTLE) { client.kv.countOf(KEY) } shouldBe null
            }
        }

        test("cannot reach an endpoint that is not one of its members") {
            withEtcd(configure = { timeouts { connect = 200.milliseconds } }) { _, client ->
                val stranger = Endpoint.parse("https://stranger:2379")
                shouldThrow<EtcdException> {
                    client.maintenance.status(
                        stranger,
                    )
                }.failure shouldBe EtcdFailure.Unreachable
            }
        }
    }
})

private suspend fun Watcher.responsesOf3(start: Long): List<WatchResponse> {
    val responses = watch("/f/".bytes) {
        prefix()
        startRevision = start
    }
    return responses.take(1).toList()
}
