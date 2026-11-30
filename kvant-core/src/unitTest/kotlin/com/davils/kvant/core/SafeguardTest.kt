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

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.krypt.core.SecretText
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.failure.StatusCode
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.fixture.countOf
import com.davils.kvant.core.fixture.withEtcd
import com.davils.kvant.core.fixture.write
import com.davils.kvant.core.protocol.schema.AuthService
import com.davils.kvant.core.protocol.schema.KvService
import com.davils.kvant.core.protocol.schema.LeaseService
import com.davils.kvant.core.protocol.schema.MaintenanceService
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val KEY: String = "/guard"
private val SETTLE = 300.milliseconds

private suspend fun EtcdClient.enableRoot() {
    auth.users.add("root", SecretText.of("root"))
    auth.roles.add("root")
    auth.users.grantRole(user = "root", role = "root")
    auth.enable()
}

class SafeguardTest : FunSpec({
    context("a write") {
        test("that grants a lease of a chosen id is never retried") {
            withEtcd { etcd, client ->
                etcd.faults.failTransport(StatusCode.UNAVAILABLE, method = LeaseService.LEASE_GRANT.fullName)
                val failure = shouldThrow<EtcdException> { client.leases.grant(30.seconds, id = 42L) }
                failure.failure.shouldBeInstanceOf<EtcdFailure.OutcomeUnknown>()
            }
        }

        test("that disarms an alarm is never retried") {
            withEtcd { etcd, client ->
                etcd.faults.raiseNoSpace()
                val alarm = client.maintenance.alarms().single()
                etcd.faults.failTransport(StatusCode.UNAVAILABLE, method = MaintenanceService.ALARM.fullName)
                val failure = shouldThrow<EtcdException> { client.maintenance.disarm(alarm) }
                failure.failure.shouldBeInstanceOf<EtcdFailure.OutcomeUnknown>()
            }
        }

        test("that etcd cancelled after proposing it has an unknown outcome") {
            withEtcd { etcd, client ->
                etcd.faults.fail(ServerError.CANCELED, method = KvService.PUT.fullName)
                val failure = shouldThrow<EtcdException> { client.kv.write(KEY to "1") }
                failure.failure.shouldBeInstanceOf<EtcdFailure.OutcomeUnknown>()
            }
        }

        test("is never retried because of a result filter the caller configured") {
            withEtcd(configure = {
                resilience {
                    retry {
                        maxAttempts = 3
                        isFailingAfterMaxAttempts = true
                        results { failIf<Any> { true } }
                    }
                }
            }) { _, client ->
                client.kv.write(KEY to "1")
                client.kv
                    .get(KEY.bytes)
                    .kvs
                    .single()
                    .version shouldBe 1L
            }
        }
    }

    context("a password client") {
        test("exchanges its token even while its bulkhead is full") {
            withEtcd { etcd, admin ->
                admin.enableRoot()
                coroutineScope {
                    val root = etcd.client(this) {
                        password("root", SecretText.of("root"))
                        resilience { bulkhead { maxConcurrentCalls = 1 } }
                    }
                    root.use { client -> client.kv.countOf(KEY) shouldBe 0L }
                }
            }
        }
    }

    context("a token") {
        test("that cannot be exchanged again after it expired fails the call") {
            withEtcd { etcd, admin ->
                admin.enableRoot()
                coroutineScope {
                    etcd.client(this) { password("root", SecretText.of("root")) }.use { root ->
                        root.kv.countOf(KEY) shouldBe 0L
                        etcd.faults.expireTokens()
                        etcd.faults.fail(ServerError.AUTH_FAILED, method = AuthService.AUTHENTICATE.fullName)
                        val failure = shouldThrow<EtcdException> { root.kv.countOf(KEY) }
                        (failure.failure as EtcdFailure.Server).error shouldBe ServerError.AUTH_FAILED
                    }
                }
            }
        }
    }

    context("a static token") {
        test("that etcd refuses ends a watch instead of reconnecting forever") {
            withEtcd { etcd, admin ->
                admin.enableRoot()
                coroutineScope {
                    etcd.client(this) { token(SecretText.of("forged")) }.use { client ->
                        val watch = client.watcher.watch(KEY.bytes)
                        val failure = shouldThrow<EtcdException> { watch.first() }
                        (failure.failure as EtcdFailure.Server).error shouldBe ServerError.INVALID_AUTH_TOKEN
                    }
                }
            }
        }
    }

    context("a watch") {
        test("whose create request is too large fails alone") {
            withEtcd(configure = { limits { maxRequestBytes = 64 } }) { _, client ->
                val watch = client.watcher.watch("x".repeat(128).bytes)
                val failure = shouldThrow<EtcdException> { watch.first() }
                failure.failure shouldBe EtcdFailure.Refused(ClientViolationCodes.REQUEST_TOO_LARGE)
            }
        }
    }

    context("a member") {
        test("whose version cannot be read is refused") {
            withEtcd(options = { version = "not a version" }, configure = { timeouts { connect = 300.milliseconds } }) {
                    _,
                    client,
                ->
                shouldThrow<EtcdException> { client.kv.countOf(KEY) }.failure shouldBe EtcdFailure.Unreachable
            }
        }
    }

    context("a closed client") {
        test("ends its watches and keepalives") {
            withEtcd { _, client ->
                val lease = client.leases.grant(30.seconds)
                val watched = async(start = CoroutineStart.UNDISPATCHED) {
                    shouldThrow<EtcdException> { client.watcher.watch(KEY.bytes).first() }
                }
                val kept = async(start = CoroutineStart.UNDISPATCHED) {
                    shouldThrow<EtcdException> { client.leases.keepAlive(lease.id).collect { } }
                }
                delay(SETTLE)
                client.close()
                watched.await().failure shouldBe EtcdFailure.Closed
                kept.await().failure shouldBe EtcdFailure.Closed
            }
        }
    }
})
