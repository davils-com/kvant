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

import com.davils.kollect.core.meterRegistry
import com.davils.konfetti.testing.testEventBus
import com.davils.kontinuity.core.backoff.fixed
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.config.ResilienceBuilder
import com.davils.kvant.core.endpoint.DnsSrvBuilder
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.failure.StatusCode
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.kv.DeleteResult
import com.davils.kvant.core.kv.GetResult
import com.davils.kvant.core.kv.KeyValue
import com.davils.kvant.core.kv.PutResult
import com.davils.kvant.core.kv.ResponseHeader
import com.davils.kvant.core.protocol.CodecLimits
import com.davils.kvant.core.protocol.fixture.SampleMessage
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.telemetry.TelemetryBuilder
import com.davils.kvant.core.txn.OperationResult
import com.davils.kvant.core.txn.TxnResult
import com.davils.kvant.core.watch.WatchEvent
import com.davils.kvant.core.watch.WatchEventType
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import kotlin.time.Duration.Companion.seconds

private val HEADER: ResponseHeader = ResponseHeader(clusterId = 1L, memberId = 1L, revision = 1L, raftTerm = 1L)
private val OTHER_HEADER: ResponseHeader = ResponseHeader(clusterId = 1L, memberId = 1L, revision = 2L, raftTerm = 1L)
private val KEY_VALUE: KeyValue = KeyValue(
    key = "k".bytes,
    value = "v".bytes,
    createRevision = 1L,
    modRevision = 1L,
    version = 1L,
    lease = 0L,
)

private fun gotOf(header: ResponseHeader): OperationResult =
    OperationResult.Got(GetResult(header = header, kvsValues = emptyList(), hasMore = false, count = 0L))

private fun putOf(header: ResponseHeader): OperationResult = OperationResult.Put(PutResult(header, previous = null))

private fun deletedOf(header: ResponseHeader): OperationResult =
    OperationResult.Deleted(DeleteResult(header = header, deleted = 0L, previousValues = emptyList()))

private fun nestedOf(header: ResponseHeader): OperationResult =
    OperationResult.Nested(TxnResult(header = header, isSucceeded = true, resultsValues = emptyList()))

class DetailsTest : FunSpec({
    context("an operation result") {
        test("equals only a result of its kind with an equal result") {
            val makers = listOf(::gotOf, ::putOf, ::deletedOf, ::nestedOf)
            makers.forEach { make ->
                make(HEADER) shouldBe make(HEADER)
                make(HEADER).hashCode() shouldBe make(HEADER).hashCode()
                make(HEADER) shouldNotBe make(OTHER_HEADER)
                makers.filter { other -> other != make }.forEach { other -> make(HEADER) shouldNotBe other(HEADER) }
            }
        }
    }

    context("a value with a previous key") {
        test("hashes the previous key") {
            val put = PutResult(header = HEADER, previous = KEY_VALUE)
            put.hashCode() shouldBe PutResult(header = HEADER, previous = KEY_VALUE).hashCode()
            put.hashCode() shouldNotBe PutResult(header = HEADER, previous = null).hashCode()
            val event = WatchEvent(type = WatchEventType.PUT, kv = KEY_VALUE, previous = KEY_VALUE)
            event.hashCode() shouldBe WatchEvent(
                type = WatchEventType.PUT,
                kv = KEY_VALUE,
                previous = KEY_VALUE,
            ).hashCode()
        }
    }

    context("a failure") {
        test("equals only a failure of its kind with equal properties") {
            val server = EtcdFailure.Server(ServerError.NO_LEADER, StatusCode.UNAVAILABLE)
            server shouldBe EtcdFailure.Server(ServerError.NO_LEADER, StatusCode.UNAVAILABLE)
            server shouldNotBe EtcdFailure.Server(ServerError.NO_LEADER, StatusCode.UNKNOWN)
            server shouldNotBe EtcdFailure.Server(ServerError.NO_SPACE, StatusCode.UNAVAILABLE)
            server shouldNotBe EtcdFailure.Transport(StatusCode.UNAVAILABLE)
            val unknown = EtcdFailure.OutcomeUnknown(StatusCode.UNAVAILABLE)
            unknown shouldNotBe EtcdFailure.OutcomeUnknown(StatusCode.UNKNOWN)
            unknown shouldNotBe EtcdFailure.Transport(StatusCode.UNAVAILABLE)
            val transport = EtcdFailure.Transport(StatusCode.UNAVAILABLE)
            transport shouldNotBe EtcdFailure.Transport(StatusCode.UNKNOWN)
            transport shouldNotBe unknown
        }
    }

    context("a description") {
        test("of the telemetry tells which parts are set") {
            val bus = testEventBus(this)
            val telemetry = TelemetryBuilder()
            telemetry.meters(meterRegistry())
            telemetry.events(bus)
            telemetry.build().toString() shouldContain "meters=true, events=true"
            bus.close()
        }

        test("of the resilience shows missing parts") {
            val resilience = ResilienceBuilder()
            resilience.circuitBreaker = null
            resilience.build().toString() shouldContain "circuitBreaker=none, bulkhead=none"
            resilience.bulkhead { }
            resilience.build().toString() shouldContain "bulkhead=Bulkhead"
        }

        test("of the resilience keeps a breaker open for seconds, also when only part of it is described") {
            val resilience = ResilienceBuilder()
            resilience.circuitBreaker?.waitInOpenState shouldBe fixed(5.seconds)
            resilience.circuitBreaker { minimumNumberOfCalls = 10 }
            val described = resilience.circuitBreaker
            described?.waitInOpenState shouldBe fixed(5.seconds)
            described?.minimumNumberOfCalls shouldBe 10
        }

        test("of a DNS SRV lookup shows a missing refresh and plaintext") {
            val lookup = DnsSrvBuilder("example.com")
            lookup.isSecure = false
            val built = lookup.build()
            built.toString() shouldContain "refreshInterval=none"
            built.recordName shouldBe "_etcd-client._tcp.example.com"
        }
    }

    context("the codec") {
        test("refuses limits above their hard bounds and below one") {
            shouldThrow<IllegalArgumentException> {
                CodecLimits(
                    maxMessageBytes = CodecLimits.HARD_MAX_MESSAGE_BYTES + 1,
                )
            }
            shouldThrow<IllegalArgumentException> { CodecLimits(maxDepth = 0) }
            shouldThrow<IllegalArgumentException> { CodecLimits(maxFields = CodecLimits.HARD_MAX_FIELDS + 1) }
        }

        test("refuses to read a field as a kind it is not") {
            val sample = message(SampleMessage)
            shouldThrow<IllegalArgumentException> { sample.long(SampleMessage.FLAG) }
            shouldThrow<IllegalArgumentException> { sample.long(SampleMessage.NUMBERS) }
            shouldThrow<IllegalArgumentException> { sample.bytes(SampleMessage.TEXT) }
            shouldThrow<IllegalArgumentException> { sample.string(SampleMessage.DATA) }
            shouldThrow<IllegalArgumentException> { sample.child(SampleMessage.TEXT) }
            shouldThrow<IllegalArgumentException> { sample.longs(SampleMessage.WORDS) }
            shouldThrow<IllegalArgumentException> { sample.byteStrings(SampleMessage.WORDS) }
            shouldThrow<IllegalArgumentException> { sample.strings(SampleMessage.CHUNKS) }
            shouldThrow<IllegalArgumentException> { sample.messages(SampleMessage.WORDS) }
            sample.has(SampleMessage.TEXT) shouldBe false
            message(SampleMessage) { set(SampleMessage.TEXT, "t") }.has(SampleMessage.TEXT) shouldBe true
        }
    }
})
