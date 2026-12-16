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

import com.davils.kvant.concurrency.election.election
import com.davils.kvant.concurrency.fixture.EtcdCluster
import com.davils.kvant.concurrency.fixture.VERSIONS
import com.davils.kvant.concurrency.fixture.bytes
import com.davils.kvant.concurrency.fixture.etcdCluster
import com.davils.kvant.concurrency.fixture.leaders
import com.davils.kvant.concurrency.fixture.numberOf
import com.davils.kvant.concurrency.fixture.text
import com.davils.kvant.concurrency.fixture.valueOf
import com.davils.kvant.concurrency.lock.EtcdMutex
import com.davils.kvant.concurrency.lock.isHeld
import com.davils.kvant.concurrency.lock.mutex
import com.davils.kvant.concurrency.lock.withLock
import com.davils.kvant.concurrency.stm.stm
import com.davils.kvant.core.EtcdClient
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.io.bytestring.decodeToString
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val MEMBERS: Int = 3
private const val WORKERS: Int = 3
private const val ROUNDS: Int = 20
private const val ACCOUNTS: Int = 4
private const val BALANCE: Int = 100
private const val COUNTER: String = "/coordination/counter"
private const val LOCK: String = "/coordination/lock"
private const val ELECTION: String = "/coordination/election"

private fun account(index: Int): String = "/stm/${index % ACCOUNTS}"

private suspend fun EtcdClient.fencedIncrements(scope: CoroutineScope) {
    val session = session(scope)
    val mutex = session.mutex(LOCK)
    var done = 0
    while (done < ROUNDS) {
        unlessUnknown {
            mutex.withLock {
                fencedIncrement(mutex)
                done += 1
            }
        }
    }
    session.close()
}

private suspend fun EtcdClient.fencedIncrement(mutex: EtcdMutex) {
    val target = numberOf(COUNTER) + 1
    var isApplied = false
    while (!isApplied) {
        val read = kv.get(COUNTER.bytes)
        val current = read.kvs.single()
        isApplied = current.value.text.toInt() == target
        if (!isApplied) unlessUnknown { fencedPut(mutex = mutex, revision = current.modRevision, target = target) }
    }
}

private suspend fun EtcdClient.fencedPut(mutex: EtcdMutex, revision: Long, target: Int) {
    val fenced = kv.txn {
        whenever {
            isHeld(mutex)
            modRevision(COUNTER.bytes) eq revision
        }
        then { put(key = COUNTER.bytes, value = target.toString().bytes) }
    }
    if (!fenced.isSucceeded) numberOf(COUNTER) shouldBe target
}

private suspend fun unlessUnknown(block: suspend () -> Unit) {
    try {
        block()
    } catch (expectedFailure: EtcdException) {
        if (expectedFailure.failure !is EtcdFailure.OutcomeUnknown) throw expectedFailure
    }
}

private suspend fun EtcdClient.transfers(worker: Int) {
    repeat(ROUNDS) { round ->
        val from = account(worker + round).bytes
        val to = account(worker + round + 1).bytes
        stm({ maxAttempts = 64 }) {
            val source = get(from)?.run { decodeToString().toInt() } ?: 0
            val target = get(to)?.run { decodeToString().toInt() } ?: 0
            put(key = from, value = "${source - 1}".bytes)
            put(key = to, value = "${target + 1}".bytes)
        }
    }
}

private suspend fun EtcdCluster.clientsIn(
    scope: CoroutineScope,
    block: suspend CoroutineScope.(List<EtcdClient>) -> Unit,
) {
    val clients = List(WORKERS) { client(scope) }
    try {
        scope.block(clients)
    } finally {
        clients.forEach(EtcdClient::close)
    }
}

class CoordinationIntegrationTest : FunSpec({
    withData(nameFn = { version -> "coordination on etcd $version" }, VERSIONS) { version ->
        etcdCluster(version, size = MEMBERS).use { cluster ->
            test("a mutex lets one session at a time increment a fenced counter while a member pauses") {
                coroutineScope {
                    cluster.clientsIn(this) { clients ->
                        clients.first().kv.put(key = COUNTER.bytes, value = "0".bytes)
                        val workers = clients.map { client -> launch { client.fencedIncrements(this) } }
                        delay(500.milliseconds)
                        cluster.pause(index = 1)
                        delay(3.seconds)
                        cluster.unpause(index = 1)
                        workers.joinAll()
                        clients.first().numberOf(COUNTER) shouldBe WORKERS * ROUNDS
                    }
                }
            }

            test("an election passes the lead on when the leader's session closes") {
                coroutineScope {
                    cluster.clientsIn(this) { [first, second] ->
                        val leading = first.session(this)
                        val following = second.session(this)
                        val observed = async(start = CoroutineStart.UNDISPATCHED) {
                            following.election(ELECTION).leaders(count = 2)
                        }
                        leading.election(ELECTION).campaign("first".bytes)
                        val campaign = async { following.election(ELECTION).campaign("second".bytes) }
                        delay(500.milliseconds)
                        leading.close()
                        campaign.await()
                        observed.await() shouldContainExactly listOf("first", "second")
                        following.close()
                    }
                }
            }

            test("transfers in software transactional memory keep the sum of the accounts") {
                coroutineScope {
                    cluster.clientsIn(this) { clients ->
                        val bank = clients.first()
                        repeat(ACCOUNTS) { index -> bank.kv.put(key = account(index).bytes, value = "$BALANCE".bytes) }
                        val transfers = clients.mapIndexed { worker, client -> launch { client.transfers(worker) } }
                        transfers.joinAll()
                        val balances = List(ACCOUNTS) { index -> bank.numberOf(account(index)) }
                        balances.sum() shouldBe ACCOUNTS * BALANCE
                        bank.valueOf(account(0)) shouldBe "${balances.first()}"
                    }
                }
            }
        }
    }
})
