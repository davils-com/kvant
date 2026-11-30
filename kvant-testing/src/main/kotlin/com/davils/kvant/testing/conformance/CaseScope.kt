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

import com.davils.kvant.core.EtcdClient
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.kv.KeyValue
import com.davils.kvant.core.kv.KeyValueStore
import com.davils.kvant.core.namespace.Namespace
import com.davils.kvant.core.watch.WatchBuilder
import com.davils.kvant.core.watch.WatchEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.withTimeout
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.decodeToString
import kotlinx.io.bytestring.encodeToByteString
import java.util.Objects
import kotlin.time.Duration.Companion.seconds

private const val REVISION_KEY: String = "revision"
private val PATIENCE = 15.seconds

internal class CaseScope(val client: EtcdClient, val space: Namespace, val tag: String) {
    val kv: KeyValueStore get() = space.kv

    fun key(name: String): ByteString = name.encodeToByteString()

    fun value(text: String): ByteString = text.encodeToByteString()

    suspend fun write(entry: Pair<String, String>): Long {
        val written = kv.put(key = key(entry.first), value = value(entry.second))
        return written.header.revision
    }

    suspend fun only(name: String): KeyValue {
        val result = kv.get(key(name))
        expectEqual(actual = result.kvs.size, expected = 1, what = "the number of values of $name")
        return result.kvs.first()
    }

    suspend fun countOf(name: String): Long {
        val result = kv.get(key(name)) { prefix() }
        return result.count
    }

    suspend fun revision(): Long {
        val result = kv.get(key(REVISION_KEY))
        return result.header.revision
    }

    suspend fun eventsOf(name: String, count: Int, configure: WatchBuilder.() -> Unit): List<WatchEvent> {
        val responses = space.watcher.watch(key(name), configure)
        val events: Flow<WatchEvent> = responses.transform { response ->
            response.events.forEach { event ->
                emit(
                    event,
                )
            }
        }
        return withTimeout(PATIENCE) { events.take(count).toList() }
    }

    suspend fun <T> patiently(block: suspend () -> T): T = withTimeout(PATIENCE) { block() }
}

internal fun expect(isMet: Boolean, what: String) {
    if (!isMet) throw AssertionError("Expected $what")
}

internal fun <T> expectEqual(actual: T, expected: T, what: String) {
    if (actual != expected) throw AssertionError("Expected $what to be ${shown(expected)}, but it was ${shown(actual)}")
}

internal fun <T : Comparable<T>> expectAbove(actual: T, floor: T, what: String) {
    if (actual <= floor) throw AssertionError("Expected $what to be above ${shown(floor)}, but it was ${shown(actual)}")
}

internal fun <T : Comparable<T>> expectAtLeast(actual: T, minimum: T, what: String) {
    if (actual < minimum) {
        throw AssertionError(
            "Expected $what to be at least ${shown(minimum)}, but it was ${shown(actual)}",
        )
    }
}

internal suspend fun expectFailure(block: suspend () -> Unit): EtcdFailure {
    val failure = try {
        block()
        null
    } catch (expectedFailure: EtcdException) {
        expectedFailure.failure
    }
    return failure ?: throw AssertionError("Expected a failure, but the call succeeded")
}

internal suspend fun expectServerError(expected: ServerError, block: suspend () -> Unit) {
    val failure = expectFailure(block)
    expectEqual(actual = (failure as? EtcdFailure.Server)?.error, expected = expected, what = "the error of etcd")
}

private fun shown(value: Any?): String = (value as? ByteString)?.decodeToString() ?: Objects.toString(value)
