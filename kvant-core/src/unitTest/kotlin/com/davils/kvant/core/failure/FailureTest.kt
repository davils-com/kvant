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

package com.davils.kvant.core.failure

import com.davils.kore.core.outcome.Outcome
import com.davils.kvant.core.ClientViolationCodes
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf

class FailureTest : FunSpec({
    test("status codes are found by number") {
        StatusCode.entries.forEach { code -> StatusCode.of(code.value) shouldBe code }
        StatusCode.of(99) shouldBe StatusCode.UNKNOWN
    }

    test("server errors are found by their exact text") {
        ServerError.entries.filter { it != ServerError.UNRECOGNIZED }.forEach { error ->
            ServerError.of(
                error.text,
            ) shouldBe error
        }
        ServerError.of("") shouldBe ServerError.UNRECOGNIZED
        ServerError.of("etcdserver: something new") shouldBe ServerError.UNRECOGNIZED
    }

    test("failures compare by value and describe themselves without content") {
        val failures = listOf(
            EtcdFailure.Server(ServerError.NO_LEADER, StatusCode.UNAVAILABLE),
            EtcdFailure.Compacted(7L),
            EtcdFailure.OutcomeUnknown(StatusCode.UNAVAILABLE),
            EtcdFailure.Transport(StatusCode.INTERNAL),
            EtcdFailure.Refused(ClientViolationCodes.INVALID_REQUEST),
            EtcdFailure.Unreachable,
            EtcdFailure.DeadlineExceeded,
            EtcdFailure.Malformed,
            EtcdFailure.Closed,
        )
        failures.forEach { failure ->
            failure.toString() shouldBe failure.description
            failure shouldBe failure
            failure.equals("text") shouldBe false
            EtcdException(failure).message shouldBe failure.description
        }
        EtcdFailure.Server(ServerError.NO_LEADER, StatusCode.UNAVAILABLE).hashCode() shouldBe
            EtcdFailure.Server(ServerError.NO_LEADER, StatusCode.UNAVAILABLE).hashCode()
        EtcdFailure.Compacted(7L).hashCode() shouldBe EtcdFailure.Compacted(7L).hashCode()
        val unknown = EtcdFailure.OutcomeUnknown(StatusCode.ABORTED)
        unknown.hashCode() shouldBe EtcdFailure.OutcomeUnknown(StatusCode.ABORTED).hashCode()
        val transport = EtcdFailure.Transport(StatusCode.ABORTED)
        transport.hashCode() shouldBe EtcdFailure.Transport(StatusCode.ABORTED).hashCode()
        EtcdFailure.Refused(ClientViolationCodes.INVALID_NAME).hashCode() shouldBe
            EtcdFailure.Refused(ClientViolationCodes.INVALID_NAME).hashCode()
        EtcdFailure.Compacted(7L) shouldNotBe EtcdFailure.Compacted(8L)
        EtcdFailure.Compacted(7L).description shouldContain "7"
    }

    test("an attempt returns failures as values") {
        attempt { 1 } shouldBe Outcome.Success(1).let { success -> attempt { success.value } }
        val failed = attempt<Int> { throw EtcdException(EtcdFailure.Closed) }
        failed.shouldBeInstanceOf<Outcome.Failure<EtcdFailure>>().failure shouldBe EtcdFailure.Closed
    }
})
