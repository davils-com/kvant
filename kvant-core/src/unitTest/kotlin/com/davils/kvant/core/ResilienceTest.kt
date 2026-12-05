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

package com.davils.kvant.core

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.endpoint.EndpointSelection
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.failure.StatusCode
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.fixture.valueOf
import com.davils.kvant.core.fixture.withEtcd
import com.davils.kvant.core.protocol.schema.KvService
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(DavilsInternal::class)
private val PUT: String = KvService.PUT.fullName

@OptIn(DavilsInternal::class)
private val RANGE: String = KvService.RANGE.fullName

private const val ELECTION_REFUSALS: Int = 4

class ResilienceTest : FunSpec({
    context("a read") {
        test("is retried when the transport fails") {
            withEtcd { etcd, client ->
                client.kv.put(key = "/r".bytes, value = "1".bytes)
                etcd.faults.failTransport(StatusCode.UNAVAILABLE, times = 2, method = RANGE)
                client.kv.valueOf("/r") shouldBe "1"
            }
        }

        test("is retried when a member has no leader") {
            withEtcd { etcd, client ->
                etcd.faults.fail(ServerError.NO_LEADER, times = 1, method = RANGE)
                client.kv.get("/r".bytes).count shouldBe 0L
            }
        }

        test("fails once the retries are used up") {
            withEtcd(configure = { resilience { retry { maxAttempts = 2 } } }) { etcd, client ->
                etcd.faults.failTransport(StatusCode.UNAVAILABLE, times = 5, method = RANGE)
                val failure = shouldThrow<EtcdException> { client.kv.get("/r".bytes) }
                failure.failure shouldBe EtcdFailure.Transport(StatusCode.UNAVAILABLE)
                etcd.faults.clear()
            }
        }

        test("is not retried for an error of etcd") {
            withEtcd { etcd, client ->
                etcd.faults.fail(ServerError.PERMISSION_DENIED, times = 1, method = RANGE)
                val failure = shouldThrow<EtcdException> { client.kv.get("/r".bytes) }
                (failure.failure as EtcdFailure.Server).error shouldBe ServerError.PERMISSION_DENIED
            }
        }
    }

    context("a write") {
        test("is never sent twice when its outcome is unknown") {
            withEtcd { etcd, client ->
                etcd.faults.failTransport(StatusCode.UNAVAILABLE, times = 1, method = PUT)
                val failure = shouldThrow<EtcdException> { client.kv.put(key = "/w".bytes, value = "1".bytes) }
                failure.failure shouldBe EtcdFailure.OutcomeUnknown(StatusCode.UNAVAILABLE)
                client.kv.get("/w".bytes).count shouldBe 0L
            }
        }

        test("is sent again when etcd refused it before applying it") {
            withEtcd { etcd, client ->
                etcd.faults.fail(ServerError.NO_LEADER, times = 1, method = PUT)
                client.kv.put(key = "/w".bytes, value = "1".bytes)
                client.kv.get("/w".bytes).count shouldBe 1L
            }
        }

        test("that timed out inside the cluster has an unknown outcome") {
            withEtcd { etcd, client ->
                etcd.faults.fail(ServerError.TIMEOUT, times = 1, method = PUT)
                val failure = shouldThrow<EtcdException> { client.kv.put(key = "/w".bytes, value = "1".bytes) }
                failure.failure.shouldBeInstanceOf<EtcdFailure.OutcomeUnknown>()
            }
        }
    }

    context("members") {
        test("that are down are skipped") {
            withEtcd(options = { members = 3 }, configure = { selection = EndpointSelection.RANDOM }) { etcd, client ->
                etcd.members[0].down()
                etcd.members[1].down()
                repeat(5) { index -> client.kv.put(key = "/m/$index".bytes, value = "1".bytes) }
                client.kv.get("/m/".bytes) { prefix() }.count shouldBe 5L
            }
        }

        test("that all fail leave the call unreachable or failing") {
            withEtcd(configure = {
                timeouts {
                    connect = 300.milliseconds
                    call = 1.seconds
                }
            }) { etcd, client ->
                etcd.members.single().down()
                val failure = shouldThrow<EtcdException> { client.kv.get("/m".bytes) }
                (failure.failure is EtcdFailure.Transport || failure.failure == EtcdFailure.DeadlineExceeded) shouldBe
                    true
                etcd.members.single().up()
            }
        }

        test("are taken by their leader first when asked") {
            withEtcd(
                options = { members = 3 },
                configure = { selection = EndpointSelection.LEADER_PREFERRED },
            ) { etcd, client ->
                client.kv.put(key = "/l".bytes, value = "1".bytes)
                val status = client.maintenance.status()
                status.header.memberId shouldBe etcd.members.first().id
            }
        }

        test("without a leader refuse calls that require one") {
            withEtcd(configure = { resilience { retry { maxAttempts = 1 } } }) { etcd, client ->
                etcd.faults.loseLeader()
                val failure = shouldThrow<EtcdException> { client.kv.get("/l".bytes) }
                (failure.failure as EtcdFailure.Server).error shouldBe ServerError.NO_LEADER
                etcd.faults.electLeader()
                client.kv.get("/l".bytes).count shouldBe 0L
            }
        }

        test("that lost their leader serve again as soon as one is elected, without an open breaker") {
            withEtcd(configure = {
                timeouts { call = 1.seconds }
                resilience {
                    retry { maxAttempts = 1 }
                    circuitBreaker { minimumNumberOfCalls = 2 }
                }
            }) { etcd, client ->
                etcd.faults.loseLeader()
                repeat(ELECTION_REFUSALS) {
                    val failure = shouldThrow<EtcdException> { client.kv.get("/e".bytes) }
                    (failure.failure as EtcdFailure.Server).error shouldBe ServerError.NO_LEADER
                }
                etcd.faults.electLeader()
                client.kv.get("/e".bytes).count shouldBe 0L
            }
        }

        test("that change their leader or time out on it are never counted against a member") {
            withEtcd(configure = {
                timeouts { call = 1.seconds }
                resilience {
                    retry { maxAttempts = 1 }
                    circuitBreaker { minimumNumberOfCalls = 2 }
                }
            }) { etcd, client ->
                etcd.faults.fail(ServerError.LEADER_CHANGED, times = 2, method = RANGE)
                etcd.faults.fail(ServerError.TIMEOUT_DUE_TO_LEADER_FAIL, times = 2, method = RANGE)
                repeat(ELECTION_REFUSALS) { shouldThrow<EtcdException> { client.kv.get("/e".bytes) } }
                client.kv.get("/e".bytes).count shouldBe 0L
            }
        }

        test("that fail on their transport are still skipped by their open breaker") {
            withEtcd(configure = {
                timeouts { call = 1.seconds }
                resilience {
                    retry { maxAttempts = 1 }
                    circuitBreaker { minimumNumberOfCalls = 2 }
                }
            }) { etcd, client ->
                etcd.faults.failTransport(StatusCode.UNAVAILABLE, times = 2, method = RANGE)
                repeat(2) { shouldThrow<EtcdException> { client.kv.get("/e".bytes) } }
                shouldThrow<EtcdException> { client.kv.get("/e".bytes) }.failure shouldBe EtcdFailure.Unreachable
            }
        }

        test("older than the minimum are refused") {
            withEtcd(options = { version = "3.4.27" }, configure = {
                timeouts {
                    connect = 300.milliseconds
                    call = 1.seconds
                }
                resilience { retry { maxAttempts = 1 } }
            }) { _, client ->
                shouldThrow<EtcdException> { client.kv.get("/v".bytes) }.failure shouldBe EtcdFailure.Unreachable
            }
        }

        test("older than the minimum are used when the policy allows it") {
            withEtcd(
                options = { version = "3.4.27" },
                configure = { version { isOlderRefused = false } },
            ) { _, client ->
                client.kv.get("/v".bytes).count shouldBe 0L
            }
        }
    }

    test("a full bulkhead refuses further calls") {
        withEtcd(configure = {
            resilience {
                bulkhead {
                    maxConcurrentCalls = 1
                    maxWaitingCalls = 0
                }
            }
        }) { etcd, client ->
            etcd.faults.loseLeader()
            val calls = (1..4).map { index ->
                async(start = CoroutineStart.UNDISPATCHED) {
                    try {
                        client.kv.get("/b/$index".bytes)
                        null
                    } catch (failure: EtcdException) {
                        failure.failure
                    }
                }
            }
            delay(100.milliseconds)
            etcd.faults.electLeader()
            val failures = calls.awaitAll()
            failures shouldContain EtcdFailure.Refused(ClientViolationCodes.TOO_MANY_CALLS)
        }
    }
})
