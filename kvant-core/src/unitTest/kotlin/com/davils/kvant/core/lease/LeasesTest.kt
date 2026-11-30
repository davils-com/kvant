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

package com.davils.kvant.core.lease

import com.davils.kore.core.failure.attempted
import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.fixture.text
import com.davils.kvant.core.fixture.withClient
import com.davils.kvant.core.fixture.withEtcd
import com.davils.kvant.core.namespace.namespaced
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class LeasesTest : FunSpec({
    context("a lease") {
        test("is granted, listed, inspected and revoked with its keys") {
            withClient { client ->
                val lease = client.leases.grant(1500.milliseconds)
                lease.ttl shouldBe 2.seconds
                client.leases.leases() shouldContain lease.id
                client.kv.put(key = "/l/a".bytes, value = "1".bytes) { this.lease = lease.id }
                val alive = client.leases.timeToLive(lease.id, isKeysReturned = true)
                alive.granted shouldBe 2.seconds
                alive.keys.map { it.text } shouldContainExactly listOf("/l/a")
                alive.isExpired shouldBe false
                val namespaced = client.namespaced("/l/")
                val inner = namespaced.leases.timeToLive(lease.id, isKeysReturned = true)
                inner.keys.map { it.text } shouldContainExactly listOf("a")
                client.leases.revoke(lease.id)
                client.leases.timeToLive(lease.id).isExpired shouldBe true
                client.kv.get("/l/a".bytes).kvs shouldBe emptyList()
                lease.toString() shouldContain "LeaseGrant"
            }
        }

        test("asks for an ID and refuses one that exists") {
            withClient { client ->
                client.leases.grant(10.seconds, id = 42L).id shouldBe 42L
                val failure = shouldThrow<EtcdException> { client.leases.grant(10.seconds, id = 42L) }
                (failure.failure as EtcdFailure.Server).error shouldBe ServerError.LEASE_EXISTS
            }
        }

        test("refuses a time to live out of bounds") {
            withClient { client ->
                val invalid = EtcdFailure.Refused(ClientViolationCodes.INVALID_REQUEST)
                shouldThrow<EtcdException> { client.leases.grant(0.seconds) }.failure shouldBe invalid
                shouldThrow<EtcdException> { client.leases.grant(10.seconds, id = -1L) }.failure shouldBe invalid
            }
        }

        test("is renewed once or kept alive while collected") {
            withClient { client ->
                val lease = client.leases.grant(3.seconds)
                client.leases.keepAliveOnce(lease.id) shouldBe 3.seconds
                val renewals = client.leases.keepAlive(lease.id)
                renewals.take(2).toList() shouldContainExactly listOf(3.seconds, 3.seconds)
            }
        }

        test("that is gone ends its keepalive") {
            withClient { client ->
                val unknown = shouldThrow<EtcdException> { client.leases.keepAliveOnce(77L) }
                (unknown.failure as EtcdFailure.Server).error shouldBe ServerError.LEASE_NOT_FOUND
                val lease = client.leases.grant(3.seconds)
                val kept = async(start = CoroutineStart.UNDISPATCHED) {
                    attempted { client.leases.keepAlive(lease.id).toList() }
                }
                delay(300.milliseconds)
                client.leases.revoke(lease.id)
                val outcome = kept.await()
                val lost = outcome.exceptionOrNull().shouldBeInstanceOf<EtcdException>()
                (lost.failure as EtcdFailure.Server).error shouldBe ServerError.LEASE_NOT_FOUND
                val revoked = shouldThrow<EtcdException> { client.leases.revoke(lease.id) }
                (revoked.failure as EtcdFailure.Server).error shouldBe ServerError.LEASE_NOT_FOUND
            }
        }

        test("that expires deletes its keys") {
            val time = TestTimeSource()
            withEtcd(options = { timeSource = time }) { _, client ->
                val lease = client.leases.grant(5.seconds)
                client.kv.put(key = "/e".bytes, value = "1".bytes) { this.lease = lease.id }
                time += 6.seconds
                client.kv.get("/e".bytes).kvs shouldBe emptyList()
                client.leases.keepAlive(lease.id).let { flow -> shouldThrow<EtcdException> { flow.first() } }
            }
        }
    }
})
