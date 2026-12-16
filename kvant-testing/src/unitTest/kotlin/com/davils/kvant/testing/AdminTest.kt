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

package com.davils.kvant.testing

import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.kv.KeyValue
import com.davils.kvant.core.kv.SortOrder
import com.davils.kvant.core.kv.SortTarget
import com.davils.kvant.core.maintenance.DowngradeAction
import com.davils.kvant.testing.fixture.bytes
import com.davils.kvant.testing.fixture.countOf
import com.davils.kvant.testing.fixture.refusedWith
import com.davils.kvant.testing.fixture.text
import com.davils.kvant.testing.fixture.valueOf
import com.davils.kvant.testing.fixture.withEtcd
import com.davils.kvant.testing.fixture.write
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.transform
import kotlinx.io.bytestring.ByteString
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

private const val PLAINTEXT: String = "http"
private const val PEER: String = "$PLAINTEXT://new:2380"
private const val PRESENT: String = "/present"
private val MISSING: ByteString = "/missing".bytes
private const val UNKNOWN_LEASE: Long = 4_242L

class AdminTest : FunSpec({
    context("the cluster") {
        test("adds, promotes, updates and removes members") {
            withEtcd { _, client ->
                val cluster = client.cluster
                val added = cluster.addMember(listOf(PEER), isLearner = true)
                added.member.isLearner shouldBe true
                added.members.size shouldBe 2
                cluster.promoteMember(added.member.id).count { member -> member.isLearner } shouldBe 0
                refusedWith(ServerError.MEMBER_NOT_LEARNER) { cluster.promoteMember(added.member.id) }
                val updated = cluster.updateMember(added.member.id, listOf("http://moved:2380"))
                updated.flatMap { member -> member.peerUrls } shouldContainExactly listOf(
                    updated.first().peerUrls.first(),
                    "http://moved:2380",
                )
                cluster.removeMember(added.member.id).size shouldBe 1
                refusedWith(ServerError.MEMBER_NOT_FOUND) { cluster.removeMember(added.member.id) }
            }
        }

        test("moves its leader, defragments and downgrades") {
            withEtcd(options = { members = 2 }) { etcd, client ->
                val target = etcd.members.last()
                client.maintenance.moveLeader(target.id)
                client.maintenance.status().leader shouldBe target.id
                client.maintenance.defragment(target.endpoint)
                client.maintenance.downgrade(DowngradeAction.VALIDATE, "3.6") shouldBe "3.6"
            }
        }

        test("hashes no revision beyond the store or below its compaction") {
            withEtcd { etcd, client ->
                val first = client.write("/h" to "1")
                val second = client.write("/h" to "2")
                val endpoint = etcd.members.first().endpoint
                client.maintenance.hashKv(endpoint).hashRevision shouldBe second
                client.kv.compact(second)
                refusedWith(ServerError.COMPACTED) { client.maintenance.hashKv(endpoint, first) }
                refusedWith(ServerError.FUTURE_REVISION) { client.maintenance.hashKv(endpoint, second + 1) }
                etcd.revision shouldBe second
            }
        }
    }

    context("a lease") {
        test("expires by the time source of the etcd and takes its keys") {
            val time = TestTimeSource()
            withEtcd(options = { timeSource = time }) { _, client ->
                val lease = client.leases.grant(10.seconds)
                client.kv.put(key = "/l".bytes, value = "1".bytes) { this.lease = lease.id }
                client.kv.put(key = "/l".bytes, value = ByteString()) {
                    isValueIgnored = true
                    isLeaseIgnored = true
                }
                client.valueOf("/l") shouldBe "1"
                time += 11.seconds
                client.countOf("/l") shouldBe 0L
                client.leases.timeToLive(lease.id).isExpired shouldBe true
            }
        }

        test("that is unknown holds no key and is not renewed") {
            withEtcd { _, client ->
                refusedWith(ServerError.LEASE_NOT_FOUND) {
                    client.kv.put(key = "/l".bytes, value = "1".bytes) { lease = UNKNOWN_LEASE }
                }
                refusedWith(ServerError.LEASE_NOT_FOUND) { client.leases.keepAliveOnce(UNKNOWN_LEASE) }
                client.leases.timeToLive(UNKNOWN_LEASE, isKeysReturned = true).keys shouldBe emptyList()
            }
        }

        test("lets go of a key that is deleted") {
            withEtcd { _, client ->
                val lease = client.leases.grant(30.seconds)
                client.kv.put(key = "/d".bytes, value = "1".bytes) { this.lease = lease.id }
                client.kv.delete("/d".bytes)
                client.leases.timeToLive(lease.id, isKeysReturned = true).keys shouldBe emptyList()
            }
        }
    }

    context("a read") {
        test("sorts by every target and filters by revisions") {
            withEtcd { _, client ->
                client.write("/s/b" to "1")
                client.write("/s/a" to "3")
                client.write("/s/a" to "2")
                val targets = listOf(SortTarget.VALUE, SortTarget.VERSION, SortTarget.CREATE, SortTarget.MOD)
                val orders = targets.map { target ->
                    val sorted = client.kv.get("/s/".bytes) {
                        prefix()
                        sort(target, SortOrder.ASCEND)
                    }
                    sorted.kvs.map { kv -> kv.key.text }
                }
                orders shouldContainExactly listOf(
                    listOf("/s/b", "/s/a"),
                    listOf("/s/b", "/s/a"),
                    listOf("/s/b", "/s/a"),
                    listOf("/s/b", "/s/a"),
                )
                val recent = client.kv.get("/s/".bytes) {
                    prefix()
                    minModRevision = 3L
                    maxModRevision = 10L
                    minCreateRevision = 3L
                    maxCreateRevision = 10L
                }
                recent.kvs.map(KeyValue::value) shouldContainExactly listOf("2".bytes)
                val early = client.kv.get("/s/".bytes) {
                    prefix()
                    maxModRevision = 2L
                }
                early.kvs.map(KeyValue::value) shouldContainExactly listOf("1".bytes)
            }
        }

        test("does not see a deleted key at a later revision and sees it before") {
            withEtcd { _, client ->
                val written = client.write("/g" to "1")
                client.kv.delete("/g".bytes)
                client.write("/other" to "1")
                client.countOf("/g") shouldBe 0L
                client.kv.get("/g".bytes) { revision = written }.count shouldBe 1L
                client.kv.get("/g".bytes) { revision = written - 1 }.count shouldBe 0L
            }
        }
    }

    context("a compaction") {
        test("keeps keys that were written after its revision") {
            withEtcd { _, client ->
                val target = client.write("/a" to "1")
                client.write("/b" to "1")
                client.write("/a" to "2")
                client.kv.compact(target)
                client.valueOf("/b") shouldBe "1"
                client.valueOf("/a") shouldBe "2"
            }
        }
    }

    context("a watch") {
        test("leaves out the deletes it filters") {
            withEtcd { _, client ->
                val start = client.write("/w" to "1")
                client.kv.delete("/w".bytes)
                client.write("/w" to "2")
                val responses = client.watcher.watch("/w".bytes) {
                    startRevision = start
                    isDeleteIgnored = true
                }
                val events = responses.transform { response -> response.events.forEach { event -> emit(event) } }
                val values = events.take(2).toList()
                values.map { event -> event.kv.value.text } shouldContainExactly listOf("1", "2")
            }
        }
    }

    context("the etcd in memory") {
        test("has 1 to 7 members") {
            shouldThrow<IllegalArgumentException> { testEtcd { members = 0 }.use { } }
            shouldThrow<IllegalArgumentException> { testEtcd { members = TestEtcdBuilder.MAX_MEMBERS + 1 }.use { } }
        }

        test("hands out clients that synchronise with the members") {
            testEtcd { members = 2 }.use { etcd ->
                coroutineScope {
                    val reached = etcd.members.take(1)
                    etcd.client(this, reached = reached, syncInterval = 1.seconds).use { client ->
                        client.endpoints.size shouldBe 1
                    }
                }
            }
        }
    }

    context("a transaction") {
        test("compares a missing key with zero revisions and no lease") {
            withEtcd { _, client ->
                val result = client.kv.txn {
                    whenever {
                        createRevision(MISSING) eq 0L
                        modRevision(MISSING) eq 0L
                        lease(MISSING) eq 0L
                        version(MISSING) lt 1L
                    }
                }
                result.isSucceeded shouldBe true
                client.write(PRESENT to "1")
                val greater = client.kv.txn { whenever { version(PRESENT.bytes) gt 0L } }
                greater.isSucceeded shouldBe true
                val notGreater = client.kv.txn { whenever { version(PRESENT.bytes) gt 1L } }
                notGreater.isSucceeded shouldBe false
            }
        }
    }
})
