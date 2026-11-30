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

package com.davils.kvant.core.kv

import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.fixture.only
import com.davils.kvant.core.fixture.text
import com.davils.kvant.core.fixture.valueText
import com.davils.kvant.core.fixture.withClient
import com.davils.kvant.core.fixture.write
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.flow.toList
import kotlinx.io.bytestring.ByteString
import kotlin.time.Duration.Companion.seconds

private suspend fun KeyValueStore.fill(vararg keys: String) {
    keys.forEach { key -> put(key = key.bytes, value = "v-$key".bytes) }
}

private suspend fun runCatchingEtcd(block: suspend () -> Unit): EtcdFailure =
    shouldThrow<EtcdException> { block() }.failure

class KeyValueStoreTest : FunSpec({
    context("a read") {
        test("finds a single key with its metadata") {
            withClient { client ->
                val written = client.kv.put(key = "/a".bytes, value = "1".bytes)
                val read = client.kv.get("/a".bytes)
                val kv = read.kvs.single()
                kv.value.text shouldBe "1"
                kv.version shouldBe 1L
                kv.createRevision shouldBe written.header.revision
                kv.modRevision shouldBe written.header.revision
                kv.lease shouldBe 0L
                read.count shouldBe 1L
                read.hasMore shouldBe false
                read.header.revision shouldBe written.header.revision
                read.header.clusterId shouldNotBe 0L
            }
        }

        test("reads a prefix, a range and every key from a key") {
            withClient { client ->
                client.kv.fill("/p/1", "/p/2", "/q/1")
                client.kv
                    .get(
                        "/p/".bytes,
                    ) { prefix() }
                    .kvs
                    .map { it.key.text } shouldContainExactly listOf("/p/1", "/p/2")
                client.kv
                    .get(
                        "/p/2".bytes,
                    ) { range("/q/2".bytes) }
                    .kvs
                    .map { it.key.text } shouldContainExactly listOf("/p/2", "/q/1")
                client.kv.get("/p/2".bytes) { fromKey() }.count shouldBe 2L
                client.kv.get(ByteString()) { prefix() }.count shouldBe 3L
            }
        }

        test("limits, counts, sorts and leaves out values") {
            withClient { client ->
                client.kv.fill("/s/1", "/s/2", "/s/3")
                val limited = client.kv.get("/s/".bytes) {
                    prefix()
                    limit = 2L
                    sort(SortTarget.KEY, SortOrder.DESCEND)
                }
                limited.kvs.map { it.key.text } shouldContainExactly listOf("/s/3", "/s/2")
                limited.hasMore shouldBe true
                limited.count shouldBe 3L
                val counted = client.kv.get("/s/".bytes) {
                    prefix()
                    isCountOnly = true
                }
                counted.kvs shouldBe emptyList()
                counted.count shouldBe 3L
                val keysOnly = client.kv.get("/s/1".bytes) { isKeysOnly = true }
                val keyOnly = keysOnly.kvs.single()
                keyOnly.value.size shouldBe 0
                SortTarget.entries.forEach { target ->
                    val sorted = client.kv.get("/s/".bytes) {
                        prefix()
                        sortTarget = target
                        sortOrder = SortOrder.ASCEND
                        isSerializable = true
                    }
                    sorted.count shouldBe 3L
                }
            }
        }

        test("filters by the revisions of creation and change") {
            withClient { client ->
                val first = client.kv.write("/r/1" to "a")
                val second = client.kv.write("/r/2" to "b")
                val filtered = client.kv.get("/r/".bytes) {
                    prefix()
                    minModRevision = second
                    maxModRevision = second
                    minCreateRevision = second
                    maxCreateRevision = second
                }
                filtered.only.key.text shouldBe "/r/2"
                val old = client.kv.get("/r/1".bytes) { revision = first }
                old.only.value.text shouldBe "a"
            }
        }

        test("of a compacted or future revision fails") {
            withClient { client ->
                val first = client.kv.write("/c" to "1")
                val second = client.kv.write("/c" to "2")
                client.kv.compact(second)
                val compacted = runCatchingEtcd { client.kv.get("/c".bytes) { revision = first } }
                (compacted as EtcdFailure.Server).error shouldBe ServerError.COMPACTED
                val future = runCatchingEtcd { client.kv.get("/c".bytes) { revision = second + 100 } }
                (future as EtcdFailure.Server).error shouldBe ServerError.FUTURE_REVISION
            }
        }

        test("refuses invalid options before sending them") {
            withClient { client ->
                val invalid = EtcdFailure.Refused(ClientViolationCodes.INVALID_REQUEST)
                runCatchingEtcd { client.kv.get(ByteString()) } shouldBe invalid
                runCatchingEtcd { client.kv.get("/x".bytes) { limit = -1L } } shouldBe invalid
                runCatchingEtcd { client.kv.get("/x".bytes) { minModRevision = -1L } } shouldBe invalid
                runCatchingEtcd { client.kv.compact(0L) } shouldBe invalid
            }
        }
    }

    context("a write") {
        test("returns the previous key and keeps the value or the lease when asked") {
            withClient { client ->
                client.kv.put(key = "/w".bytes, value = "1".bytes)
                val replaced = client.kv.put(key = "/w".bytes, value = "2".bytes) { isPreviousReturned = true }
                replaced.previous.valueText shouldBe "1"
                val lease = client.leases.grant(30.seconds)
                client.kv.put(key = "/w".bytes, value = ByteString()) {
                    isValueIgnored = true
                    this.lease = lease.id
                }
                val leased = client.kv
                    .get("/w".bytes)
                    .kvs
                    .single()
                leased.value.text shouldBe "2"
                leased.lease shouldBe lease.id
                client.kv.put(key = "/w".bytes, value = "3".bytes) { isLeaseIgnored = true }
                client.kv
                    .get("/w".bytes)
                    .kvs
                    .single()
                    .lease shouldBe lease.id
            }
        }

        test("refuses an empty key and contradicting options") {
            withClient { client ->
                val invalid = EtcdFailure.Refused(ClientViolationCodes.INVALID_REQUEST)
                runCatchingEtcd { client.kv.put(key = ByteString(), value = "v".bytes) } shouldBe invalid
                runCatchingEtcd {
                    client.kv.put(
                        key = "/k".bytes,
                        value = "v".bytes,
                    ) { isValueIgnored = true }
                } shouldBe invalid
                runCatchingEtcd {
                    client.kv.put(key = "/k".bytes, value = "v".bytes) {
                        isLeaseIgnored = true
                        lease = 1L
                    }
                } shouldBe invalid
                runCatchingEtcd { client.kv.put(key = "/k".bytes, value = "v".bytes) { lease = -1L } } shouldBe invalid
            }
        }

        test("to an unknown lease fails") {
            withClient { client ->
                val failure = runCatchingEtcd { client.kv.put(key = "/k".bytes, value = "v".bytes) { lease = 99L } }
                (failure as EtcdFailure.Server).error shouldBe ServerError.LEASE_NOT_FOUND
            }
        }

        test("larger than the limit is refused before it is sent") {
            withClient({ limits { maxRequestBytes = 64 } }) { client ->
                val failure = runCatchingEtcd {
                    client.kv.put(
                        key = "/big".bytes,
                        value = ByteString(ByteArray(128)),
                    )
                }
                failure shouldBe EtcdFailure.Refused(ClientViolationCodes.REQUEST_TOO_LARGE)
            }
        }
    }

    context("a deletion") {
        test("deletes a key, a prefix and a range and returns them when asked") {
            withClient { client ->
                client.kv.fill("/d/1", "/d/2", "/d/3", "/e/1")
                client.kv.delete("/d/1".bytes).deleted shouldBe 1L
                val prefixed = client.kv.delete("/d/".bytes) {
                    prefix()
                    isPreviousReturned = true
                }
                prefixed.deleted shouldBe 2L
                prefixed.previous.map { it.key.text } shouldContainExactly listOf("/d/2", "/d/3")
                client.kv.delete("/e".bytes) { range("/f".bytes) }.deleted shouldBe 1L
                client.kv.fill("/z/1")
                client.kv.delete("/z".bytes) { fromKey() }.deleted shouldBe 1L
                runCatchingEtcd {
                    client.kv.delete(
                        ByteString(),
                    )
                } shouldBe EtcdFailure.Refused(ClientViolationCodes.INVALID_REQUEST)
            }
        }
    }

    context("a listing") {
        test("pages through a prefix at one revision") {
            withClient { client ->
                val keys = (1..7).map { index -> "/l/$index" }
                keys.forEach { key -> client.kv.write(key to "v") }
                client.kv.fill("/m/1")
                val pages = client.kv.list("/l/".bytes) {
                    pageSize = 3
                    isKeysOnly = true
                    isSerializable = true
                }
                val listed = pages.toList()
                listed.map { it.key.text } shouldContainExactly keys
                val all = client.kv.list(ByteString())
                all.toList().size shouldBe 8
            }
        }

        test("refuses a page size out of bounds") {
            withClient { client ->
                val failure = runCatchingEtcd { client.kv.list("/l/".bytes) { pageSize = 0 }.toList() }
                failure shouldBe EtcdFailure.Refused(ClientViolationCodes.INVALID_REQUEST)
            }
        }
    }

    test("values never appear in the text of results") {
        withClient { client ->
            client.kv.put(key = "/secret".bytes, value = "password".bytes)
            val read = client.kv.get("/secret".bytes)
            val shown = read.kvs.single().toString()
            shown shouldNotContain "password"
            shown shouldContain "bytes"
        }
    }
})
