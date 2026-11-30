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

import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.kv.KeyValue
import com.davils.kvant.core.kv.SortOrder
import com.davils.kvant.core.kv.SortTarget
import kotlinx.coroutines.flow.toList

private const val FUTURE: Long = 1_000_000L
private val RANGED: List<String> = listOf("r/a", "r/b", "r/c")
private val LISTED: List<String> = List(5) { index -> "l/$index" }

internal val KV_CASES: List<ConformanceCase> = listOf(
    ConformanceCase("a put keeps the creation of a key and counts its versions") {
        val first = kv.put(key = key("p"), value = value("1"))
        val before = only("p")
        val second = kv.put(key = key("p"), value = value("2")) { isPreviousReturned = true }
        expectEqual(actual = second.previous, expected = before, what = "the previous value")
        val read = only("p")
        expectEqual(actual = read.value, expected = value("2"), what = "the value")
        expectEqual(actual = read.version, expected = 2L, what = "the version")
        expectEqual(actual = read.createRevision, expected = first.header.revision, what = "the creation")
        expectEqual(actual = read.modRevision, expected = second.header.revision, what = "the modification")
    },
    ConformanceCase("a range by prefix is counted, limited, sorted and reduced to keys") {
        RANGED.forEach { name -> write(name to name) }
        val limited = kv.get(key("r/")) {
            prefix()
            limit = 2L
        }
        expectEqual(actual = limited.kvs.size, expected = 2, what = "the number of limited values")
        expect(isMet = limited.hasMore, what = "a limited range to have more")
        expectEqual(actual = limited.count, expected = 3L, what = "the count of the range")
        val descending = kv.get(key("r/")) {
            prefix()
            sort(SortTarget.KEY, SortOrder.DESCEND)
        }
        val keys = descending.kvs.map(KeyValue::key)
        expectEqual(actual = keys, expected = RANGED.reversed().map(::key), what = "the keys in descending order")
        val counted = kv.get(key("r/")) {
            prefix()
            isCountOnly = true
        }
        expectEqual(actual = counted.kvs.size, expected = 0, what = "the values of a count")
        expectEqual(actual = counted.count, expected = 3L, what = "the count")
        val bare = kv.get(key("r/")) {
            prefix()
            isKeysOnly = true
        }
        val sizes = bare.kvs.map { kv -> kv.value.size }
        expectEqual(actual = sizes, expected = listOf(0, 0, 0), what = "the sizes of the values of bare keys")
    },
    ConformanceCase("an older revision is read as it was") {
        val old = write("o" to "1")
        write("o" to "2")
        val then = kv.get(key("o")) { revision = old }
        expectEqual(actual = then.kvs.map(KeyValue::value), expected = listOf(value("1")), what = "the older value")
    },
    ConformanceCase("a delete by prefix returns what it removed") {
        write("d/a" to "1")
        write("d/b" to "2")
        val deleted = kv.delete(key("d/")) {
            prefix()
            isPreviousReturned = true
        }
        expectEqual(actual = deleted.deleted, expected = 2L, what = "the number of deleted keys")
        expectEqual(actual = deleted.previous.size, expected = 2, what = "the number of previous values")
        expectEqual(actual = countOf("d/"), expected = 0L, what = "the keys left")
    },
    ConformanceCase("a listing pages through a prefix in the order of the keys") {
        LISTED.forEach { name -> write(name to name) }
        val listed = kv.list(key("l/")) { pageSize = 2 }
        val keys = patiently { listed.toList() }.map(KeyValue::key)
        expectEqual(actual = keys, expected = LISTED.map(::key), what = "the listed keys")
    },
    ConformanceCase("a compacted revision cannot be read and a future one is refused") {
        val old = write("c" to "1")
        val current = write("c" to "2")
        kv.compact(current)
        expectServerError(ServerError.COMPACTED) { kv.get(key("c")) { revision = old } }
        expectServerError(ServerError.FUTURE_REVISION) { kv.get(key("c")) { revision = current + FUTURE } }
    },
)
