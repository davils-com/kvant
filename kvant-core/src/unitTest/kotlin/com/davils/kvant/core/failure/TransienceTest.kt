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

import com.davils.knot.failure.FailureSeverity
import com.davils.knot.failure.failures
import com.davils.kvant.core.ClientViolationCodes
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.coroutineScope

class TransienceTest : FunSpec({
    context("a failure that passes by itself") {
        listOf(
            EtcdFailure.Unreachable,
            EtcdFailure.DeadlineExceeded,
            EtcdFailure.Transport(StatusCode.UNAVAILABLE),
            EtcdFailure.Transport(StatusCode.ABORTED),
            EtcdFailure.Server(ServerError.NO_LEADER, StatusCode.UNAVAILABLE),
            EtcdFailure.Server(ServerError.LEADER_CHANGED, StatusCode.UNAVAILABLE),
            EtcdFailure.Server(ServerError.TIMEOUT_DUE_TO_LEADER_FAIL, StatusCode.UNAVAILABLE),
            EtcdFailure.Server(ServerError.TOO_MANY_REQUESTS, StatusCode.RESOURCE_EXHAUSTED),
        ).forEach { failure ->
            test(failure.description) { failure.isTransient shouldBe true }
        }
    }

    context("a failure that ends the operation") {
        listOf(
            EtcdFailure.Server(ServerError.PERMISSION_DENIED, StatusCode.PERMISSION_DENIED),
            EtcdFailure.Server(ServerError.EMPTY_KEY, StatusCode.INVALID_ARGUMENT),
            EtcdFailure.Transport(StatusCode.INVALID_ARGUMENT),
            EtcdFailure.Transport(StatusCode.UNKNOWN),
            EtcdFailure.Compacted(7L),
            EtcdFailure.OutcomeUnknown(StatusCode.UNAVAILABLE),
            EtcdFailure.Refused(ClientViolationCodes.REQUEST_TOO_LARGE),
            EtcdFailure.Malformed,
            EtcdFailure.Closed,
        ).forEach { failure ->
            test(failure.description) { failure.isTransient shouldBe false }
        }
    }

    context("a failure handler that knows the failures of etcd") {
        test("ignores the transient ones and those of a closed client") {
            coroutineScope {
                failures(this) { classify { etcdFailures() } }.use { handler ->
                    val classification = handler.configuration.classification
                    classification.severityOf(EtcdException(EtcdFailure.Unreachable)) shouldBe null
                    classification.severityOf(EtcdException(EtcdFailure.Closed)) shouldBe null
                }
            }
        }

        test("reports every other failure of etcd as recoverable and never as fatal") {
            coroutineScope {
                failures(this) { classify { etcdFailures() } }.use { handler ->
                    val classification = handler.configuration.classification
                    val denied = EtcdFailure.Server(ServerError.PERMISSION_DENIED, StatusCode.PERMISSION_DENIED)
                    classification.severityOf(EtcdException(denied)) shouldBe FailureSeverity.Recoverable
                    val unknown = EtcdFailure.OutcomeUnknown(StatusCode.UNAVAILABLE)
                    classification.severityOf(EtcdException(unknown)) shouldBe FailureSeverity.Recoverable
                    classification.severityOf(IllegalStateException("defect")) shouldBe FailureSeverity.Recoverable
                }
            }
        }
    }
})
