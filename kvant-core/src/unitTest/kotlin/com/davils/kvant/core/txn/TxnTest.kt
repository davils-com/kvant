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

package com.davils.kvant.core.txn

import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.fixture.only
import com.davils.kvant.core.fixture.text
import com.davils.kvant.core.fixture.withClient
import com.davils.kvant.core.fixture.write
import com.davils.kvant.core.kv.KeyValueStore
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf

private suspend fun KeyValueStore.passes(conditions: ConditionsBuilder.() -> Unit): Boolean =
    txn { whenever(conditions) }.isSucceeded

private val LOCK = "/lock".bytes

class TxnTest : FunSpec({
    context("a condition") {
        test("compares versions, revisions, leases and values with every operator") {
            withClient { client ->
                val revision = client.kv.write("/t" to "b")
                client.kv.passes { version("/t".bytes) eq 1L } shouldBe true
                client.kv.passes { version("/t".bytes) ne 1L } shouldBe false
                client.kv.passes { createRevision("/t".bytes) eq revision } shouldBe true
                client.kv.passes { modRevision("/t".bytes) gt revision - 1 } shouldBe true
                client.kv.passes { modRevision("/t".bytes) lt revision } shouldBe false
                client.kv.passes { lease("/t".bytes) eq 0L } shouldBe true
                client.kv.passes { value("/t".bytes) eq "b".bytes } shouldBe true
                client.kv.passes { value("/t".bytes) ne "b".bytes } shouldBe false
                client.kv.passes { value("/t".bytes) gt "a".bytes } shouldBe true
                client.kv.passes { value("/t".bytes) lt "a".bytes } shouldBe false
            }
        }

        test("on an absent key sees zeros and no value") {
            withClient { client ->
                client.kv.passes { createRevision("/none".bytes) eq 0L } shouldBe true
                client.kv.passes { value("/none".bytes) eq "".bytes } shouldBe false
            }
        }

        test("over a prefix must pass for every key") {
            withClient { client ->
                client.kv.put(key = "/p/1".bytes, value = "x".bytes)
                client.kv.put(key = "/p/2".bytes, value = "y".bytes)
                client.kv.passes { version("/p/".bytes).prefix() eq 1L } shouldBe true
                client.kv.passes { value("/p/".bytes).prefix() eq "x".bytes } shouldBe false
            }
        }
    }

    context("the branches") {
        test("run the operations of then or otherwise atomically") {
            withClient { client ->
                val created = client.kv.txn {
                    whenever { createRevision(LOCK) eq 0L }
                    then {
                        put(key = LOCK, value = "me".bytes)
                        get(LOCK)
                    }
                    otherwise { get(LOCK) }
                }
                created.isSucceeded shouldBe true
                created.results[0].shouldBeInstanceOf<OperationResult.Put>()
                val got = created.results[1] as OperationResult.Got
                got.result.only.value.text shouldBe "me"
                val taken = client.kv.txn {
                    whenever { createRevision(LOCK) eq 0L }
                    then { put(key = LOCK, value = "other".bytes) }
                    otherwise {
                        delete(LOCK) { isPreviousReturned = true }
                        txn {
                            whenever { version(LOCK) eq 0L }
                            then { put(key = "/next".bytes, value = "1".bytes) }
                        }
                    }
                }
                taken.isSucceeded shouldBe false
                (taken.results[0] as OperationResult.Deleted).result.deleted shouldBe 1L
                val nested = (taken.results[1] as OperationResult.Nested).result
                nested.isSucceeded shouldBe true
                nested.results.single().toString() shouldContain "Put"
                taken.toString() shouldContain "TxnResult"
            }
        }
    }

    context("a transaction that is too large") {
        test("is refused for too many operations") {
            withClient({ limits { maxTransactionOperations = 2 } }) { client ->
                val failure = shouldThrow<EtcdException> {
                    client.kv.txn { then { repeat(3) { index -> put(key = "/k$index".bytes, value = "v".bytes) } } }
                }
                failure.failure shouldBe EtcdFailure.Refused(ClientViolationCodes.TRANSACTION_TOO_LARGE)
                val nested = shouldThrow<EtcdException> {
                    client.kv.txn {
                        then {
                            txn {
                                then {
                                    repeat(
                                        3,
                                    ) { index -> put(key = "/n$index".bytes, value = "v".bytes) }
                                }
                            }
                        }
                    }
                }
                nested.failure shouldBe EtcdFailure.Refused(ClientViolationCodes.TRANSACTION_TOO_LARGE)
            }
        }

        test("is refused for nesting too deep") {
            val failure = shouldThrow<EtcdException> { nest(TxnBuilder(), depth = 9) }
            failure.failure shouldBe EtcdFailure.Refused(ClientViolationCodes.TRANSACTION_TOO_LARGE)
        }
    }

    test("results compare by their content") {
        withClient { client ->
            client.kv.put(key = "/eq".bytes, value = "1".bytes)
            val first = client.kv.txn { then { get("/eq".bytes) } }
            val second = client.kv.txn { then { get("/eq".bytes) } }
            first shouldBe second
            first.hashCode() shouldBe second.hashCode()
            first.results.single() shouldBe second.results.single()
            first.results.single().hashCode() shouldBe second.results.single().hashCode()
        }
    }
})

private fun nest(builder: TxnBuilder, depth: Int) {
    if (depth == 0) return
    builder.then { txn { nest(this, depth - 1) } }
}
