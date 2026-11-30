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

import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.failure.StatusCode
import com.davils.kvant.testing.conformance.expect
import com.davils.kvant.testing.conformance.expectAbove
import com.davils.kvant.testing.conformance.expectAtLeast
import com.davils.kvant.testing.conformance.expectEqual
import com.davils.kvant.testing.conformance.expectFailure
import com.davils.kvant.testing.conformance.expectServerError
import com.davils.kvant.testing.fixture.bytes
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class ExpectationsTest : FunSpec({
    test("an expectation that is not met fails with what was expected") {
        expect(isMet = true, what = "nothing")
        shouldThrow<AssertionError> { expect(isMet = false, what = "a leader") }.message shouldBe "Expected a leader"
    }

    test("an equality that does not hold shows both sides, bytes as text") {
        expectEqual(actual = 1, expected = 1, what = "one")
        val failure = shouldThrow<AssertionError> {
            expectEqual(
                actual = "b".bytes,
                expected = "a".bytes,
                what = "key",
            )
        }
        failure.message shouldBe "Expected key to be a, but it was b"
        shouldThrow<AssertionError> { expectEqual(actual = 2, expected = 1, what = "count") }.message shouldContain "2"
        shouldThrow<AssertionError> {
            expectEqual(
                actual = null,
                expected = 1,
                what = "count",
            )
        }.message shouldContain "null"
    }

    test("a comparison that does not hold shows the bound") {
        expectAbove(actual = 2, floor = 1, what = "two")
        expectAtLeast(actual = 1, minimum = 1, what = "one")
        shouldThrow<AssertionError> { expectAbove(actual = 1, floor = 1, what = "one") }.message shouldContain "above 1"
        shouldThrow<AssertionError> {
            expectAtLeast(
                actual = 0,
                minimum = 1,
                what = "zero",
            )
        }.message shouldContain "least"
    }

    test("a failure is expected of a call that fails and refused of one that succeeds") {
        val server = EtcdFailure.Server(ServerError.NO_LEADER, StatusCode.UNAVAILABLE)
        expectFailure { throw EtcdException(server) } shouldBe server
        shouldThrow<AssertionError> { expectFailure { } }.message shouldContain "succeeded"
        expectServerError(ServerError.NO_LEADER) { throw EtcdException(server) }
        shouldThrow<AssertionError> {
            expectServerError(ServerError.NO_LEADER) { throw EtcdException(EtcdFailure.Malformed) }
        }
    }
})
