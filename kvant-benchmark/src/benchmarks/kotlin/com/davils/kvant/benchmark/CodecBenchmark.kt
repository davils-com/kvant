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

package com.davils.kvant.benchmark

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.MessageCodec
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.EventMessage
import com.davils.kvant.core.protocol.schema.KeyValueMessage
import com.davils.kvant.core.protocol.schema.RangeResponseMessage
import com.davils.kvant.core.protocol.schema.ResponseHeaderMessage
import com.davils.kvant.core.protocol.schema.WatchResponseMessage
import kotlinx.benchmark.Benchmark
import kotlinx.benchmark.Scope
import kotlinx.benchmark.State
import kotlinx.io.bytestring.encodeToByteString

private const val KEYS: Int = 100
private const val EVENTS: Int = 50
private const val VALUE_BYTES: Int = 256

private fun keyValueOf(index: Int): Message = message(KeyValueMessage) {
    set(KeyValueMessage.KEY, "/benchmark/key/$index".encodeToByteString())
    set(KeyValueMessage.VALUE, "v".repeat(VALUE_BYTES).encodeToByteString())
    set(KeyValueMessage.CREATE_REVISION, index + 1L)
    set(KeyValueMessage.MOD_REVISION, index + 2L)
    set(KeyValueMessage.VERSION, 1L)
}

private val HEADER: Message = message(ResponseHeaderMessage) {
    set(ResponseHeaderMessage.CLUSTER_ID, 1L)
    set(ResponseHeaderMessage.MEMBER_ID, 2L)
    set(ResponseHeaderMessage.REVISION, KEYS + 2L)
    set(ResponseHeaderMessage.RAFT_TERM, 3L)
}

@State(Scope.Benchmark)
class CodecBenchmark {
    private val codec: MessageCodec = MessageCodec()

    private val range: Message = message(RangeResponseMessage) {
        set(RangeResponseMessage.HEADER, HEADER)
        addMessages(RangeResponseMessage.KVS, List(KEYS, ::keyValueOf))
        set(RangeResponseMessage.COUNT, KEYS.toLong())
    }

    private val watch: Message = message(WatchResponseMessage) {
        set(WatchResponseMessage.HEADER, HEADER)
        set(WatchResponseMessage.WATCH_ID, 1L)
        addMessages(
            WatchResponseMessage.EVENTS,
            List(EVENTS) { index -> message(EventMessage) { set(EventMessage.KV, keyValueOf(index)) } },
        )
    }

    private val rangeBytes: ByteArray = codec.encode(range)

    private val watchBytes: ByteArray = codec.encode(watch)

    @Benchmark
    fun encodeRange(): ByteArray = codec.encode(range)

    @Benchmark
    fun decodeRange(): Message = codec.decode(RangeResponseMessage, rangeBytes)

    @Benchmark
    fun encodeWatch(): ByteArray = codec.encode(watch)

    @Benchmark
    fun decodeWatch(): Message = codec.decode(WatchResponseMessage, watchBytes)
}
