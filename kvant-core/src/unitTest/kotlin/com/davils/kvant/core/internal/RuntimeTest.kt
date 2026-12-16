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

package com.davils.kvant.core.internal

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.krypt.core.SecretText
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.failure.StatusCode
import com.davils.kvant.core.internal.client.KeptLease
import com.davils.kvant.core.internal.client.PasswordToken
import com.davils.kvant.core.internal.client.Reporter
import com.davils.kvant.core.internal.client.SnapshotDigest
import com.davils.kvant.core.internal.client.isFinal
import com.davils.kvant.core.internal.client.outcomeOf
import com.davils.kvant.core.internal.fixture.GatedExchange
import com.davils.kvant.core.internal.fixture.RecordingCall
import com.davils.kvant.core.internal.grpc.Duplex
import com.davils.kvant.core.internal.grpc.StreamEvent
import com.davils.kvant.core.internal.grpc.UnaryListener
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.fixture.SampleMessage
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.security.Authentication
import com.davils.kvant.core.telemetry.Telemetry
import io.grpc.Metadata
import io.grpc.Status
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import java.security.MessageDigest
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

private const val DIGEST_BYTES: Int = 32
private const val FIRST_TOKEN: String = "token-1"

private fun tokenOf(exchange: GatedExchange): PasswordToken = PasswordToken(
    credential = Authentication.Password("user", SecretText.of("secret")),
    exchange = exchange,
    reporter = Reporter("test", Telemetry.None),
)

private fun outcomeOfDoubleAnswer(): Result<Message>? {
    var outcome: Result<Message>? = null
    val listener = UnaryListener { result -> outcome = result }
    listener.onMessage(message(SampleMessage))
    listener.onMessage(message(SampleMessage))
    listener.onClose(Status.OK, Metadata())
    return outcome
}

class RuntimeTest : FunSpec({
    context("a duplex stream") {
        test("ignores requests and sends once it is cancelled") {
            val call = RecordingCall()
            val duplex = Duplex(call, Channel<StreamEvent>())
            duplex.request(1)
            duplex.send(ByteArray(1)) shouldBe true
            duplex.cancel()
            duplex.cancel()
            duplex.request(1)
            duplex.send(ByteArray(1)) shouldBe false
            call.requested shouldBe 1
            call.sent shouldBe 1
            call.cancels shouldBe 1
        }

        test("is closed when its transport has already terminated") {
            val call = RecordingCall(isRejecting = true)
            val duplex = Duplex(call, Channel<StreamEvent>())
            duplex.cancel()
            duplex.send(ByteArray(1)) shouldBe false
            call.cancels shouldBe 1
        }
    }

    context("a unary call") {
        test("that answers twice fails instead of returning the last answer") {
            outcomeOfDoubleAnswer()?.isFailure shouldBe true
        }
    }

    context("a password token") {
        test("is exchanged once for callers that wait together") {
            val exchange = GatedExchange()
            val tokens = tokenOf(exchange)
            val first = async(start = CoroutineStart.UNDISPATCHED) { tokens.current() }
            val second = async(start = CoroutineStart.UNDISPATCHED) { tokens.current() }
            exchange.gate.complete(Unit)
            first.await() shouldBe FIRST_TOKEN
            second.await() shouldBe FIRST_TOKEN
            exchange.exchanges shouldBe 1
        }

        test("is kept when another token is invalidated and exchanged again when it is") {
            val exchange = GatedExchange()
            exchange.gate.complete(Unit)
            val tokens = tokenOf(exchange)
            tokens.current() shouldBe FIRST_TOKEN
            tokens.invalidate("token-0")
            tokens.current() shouldBe FIRST_TOKEN
            tokens.invalidate(FIRST_TOKEN)
            tokens.current() shouldBe "token-2"
        }
    }

    context("a failure") {
        test("is final only when etcd refused it for good") {
            isFinal(EtcdFailure.Server(ServerError.AUTH_FAILED, StatusCode.INVALID_ARGUMENT)) shouldBe true
            isFinal(EtcdFailure.Server(ServerError.NO_LEADER, StatusCode.UNAVAILABLE)) shouldBe false
            isFinal(EtcdFailure.Server(ServerError.TIMEOUT, StatusCode.UNAVAILABLE)) shouldBe false
            isFinal(EtcdFailure.Server(ServerError.INVALID_AUTH_TOKEN, StatusCode.UNAUTHENTICATED)) shouldBe false
            isFinal(EtcdFailure.Transport(StatusCode.UNAVAILABLE)) shouldBe false
        }

        test("is counted by its kind") {
            outcomeOf(EtcdFailure.Compacted(1L)) shouldBe "compacted"
        }
    }

    context("a kept lease") {
        test("is not expired before its first renewal") {
            val lease = KeptLease(1L)
            lease.isExpired shouldBe false
            lease.expiresAt = TimeSource.Monotonic.markNow() - 1.seconds
            lease.isExpired shouldBe true
        }
    }

    context("a snapshot digest") {
        test("accepts data followed by its SHA-256") {
            val data = ByteArray(100) { index -> index.toByte() }
            val digest = SnapshotDigest(maxBytes = 1_000L)
            digest.update(data)
            digest.update(MessageDigest.getInstance("SHA-256").digest(data))
            digest.verify()
        }

        test("refuses data shorter than a digest or with another digest") {
            val short = SnapshotDigest(maxBytes = 1_000L)
            short.update(ByteArray(DIGEST_BYTES - 1))
            shouldThrow<EtcdException> { short.verify() }.failure shouldBe EtcdFailure.Malformed
            val wrong = SnapshotDigest(maxBytes = 1_000L)
            wrong.update(ByteArray(DIGEST_BYTES * 2))
            shouldThrow<EtcdException> { wrong.verify() }.failure shouldBe EtcdFailure.Malformed
        }
    }
})
