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

package com.davils.kvant.testing.conformance

import com.davils.kvant.core.kv.KeyValue
import com.davils.kvant.core.txn.OperationResult

internal val TXN_CASES: List<ConformanceCase> = listOf(
    ConformanceCase("a transaction applies its success branch only while every condition holds") {
        repeat(2) { round ->
            val result = kv.txn {
                whenever { version(key("t")) eq 0L }
                then { put(key = key("t"), value = value("1")) }
                otherwise { get(key("t")) }
            }
            expectEqual(actual = result.isSucceeded, expected = round == 0, what = "the success of round $round")
        }
        val last = kv.txn { otherwise { get(key("t")) } }
        expectEqual(actual = last.isSucceeded, expected = true, what = "the success without conditions")
        expectEqual(actual = last.results.size, expected = 0, what = "the results of an empty success branch")
    },
    ConformanceCase("a transaction reports the revision of its writes") {
        val result = kv.txn { then { put(key = key("x"), value = value("1")) } }
        expectEqual(actual = result.header.revision, expected = only("x").modRevision, what = "the revision of the txn")
        val read = kv.txn { then { get(key("x")) } }
        expectEqual(actual = read.header.revision, expected = result.header.revision, what = "the revision of a read")
    },
    ConformanceCase("conditions compare values, revisions and leases") {
        val revision = write("v" to "1")
        val held = kv.txn {
            whenever {
                value(key("v")) eq value("1")
                modRevision(key("v")) eq revision
                createRevision(key("v")) gt 0L
                lease(key("v")) eq 0L
                version(key("v")) lt 2L
            }
        }
        expect(isMet = held.isSucceeded, what = "every condition to hold")
        val changed = kv.txn { whenever { value(key("v")) ne value("1") } }
        expectEqual(actual = changed.isSucceeded, expected = false, what = "the success of an unchanged value")
        val missing = kv.txn { whenever { value(key("missing")) eq value("") } }
        expectEqual(actual = missing.isSucceeded, expected = false, what = "the success on the value of a missing key")
        val greater = kv.txn { whenever { value(key("v")) gt value("0") } }
        val lesser = kv.txn { whenever { value(key("v")) lt value("0") } }
        val outcomes = listOf(greater.isSucceeded, lesser.isSucceeded)
        expectEqual(actual = outcomes, expected = listOf(true, false), what = "the comparisons of bytes")
    },
    ConformanceCase("a transaction answers every operation with a result of its kind") {
        write("n/read" to "r")
        val result = kv.txn {
            then {
                txn { then { put(key = key("n/nested"), value = value("1")) } }
                get(key("n/read"))
                delete(key("n/gone"))
            }
        }
        val kinds = result.results.map { operation -> operation::class.simpleName }
        expectEqual(actual = kinds, expected = listOf("Nested", "Got", "Deleted"), what = "the kinds of results")
        val got = result.results[1] as OperationResult.Got
        expectEqual(actual = got.result.kvs.map(KeyValue::value), expected = listOf(value("r")), what = "the read")
        expectEqual(actual = only("n/nested").value, expected = value("1"), what = "the nested write")
    },
)
