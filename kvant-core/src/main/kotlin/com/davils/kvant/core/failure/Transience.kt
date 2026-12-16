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

import com.davils.knot.failure.classify.FailureClassificationBuilder

private val TRANSIENT_FAILURES: Set<EtcdFailure> = setOf(EtcdFailure.Unreachable, EtcdFailure.DeadlineExceeded)

private val TRANSIENT_ERRORS: Set<ServerError?> = setOf(
    ServerError.NO_LEADER,
    ServerError.NOT_LEADER,
    ServerError.LEADER_CHANGED,
    ServerError.STOPPED,
    ServerError.TIMEOUT,
    ServerError.TIMEOUT_DUE_TO_LEADER_FAIL,
    ServerError.TIMEOUT_DUE_TO_CONNECTION_LOST,
    ServerError.TIMEOUT_WAIT_APPLIED_INDEX,
    ServerError.TOO_MANY_REQUESTS,
    ServerError.UNHEALTHY,
    ServerError.CLUSTER_VERSION_UNAVAILABLE,
    ServerError.CANCELED,
    ServerError.DEADLINE_EXCEEDED,
)

private val TRANSIENT_CODES: Set<StatusCode?> = setOf(StatusCode.UNAVAILABLE, StatusCode.ABORTED)

/**
 * Whether a call that failed this way may succeed when it is made again later, unchanged.
 *
 * Transient are [EtcdFailure.Unreachable], [EtcdFailure.DeadlineExceeded], a [EtcdFailure.Transport] with
 * [StatusCode.UNAVAILABLE] or [StatusCode.ABORTED], and a [EtcdFailure.Server] whose error says that the cluster is
 * electing a leader, lost its leader, is overloaded, unhealthy or stopping, or timed out, such as
 * [ServerError.NO_LEADER], [ServerError.LEADER_CHANGED], [ServerError.TIMEOUT_DUE_TO_LEADER_FAIL] and
 * [ServerError.TOO_MANY_REQUESTS]. Every other failure ends the operation: a refused or invalid request, such as
 * [ServerError.PERMISSION_DENIED] or an error with [StatusCode.INVALID_ARGUMENT], a compacted revision, a malformed
 * answer, a closed client and [EtcdFailure.OutcomeUnknown], after which the caller must read before it writes again.
 *
 * Transient says nothing about whether a write may be sent again: that is
 * [ServerError.isRefusedBeforeApply], and a write whose outcome is unknown is never transient.
 *
 * @since 2.0.0
 */
public val EtcdFailure.isTransient: Boolean
    get() {
        val error = (this as? EtcdFailure.Server)?.error
        val code = (this as? EtcdFailure.Transport)?.code
        return this in TRANSIENT_FAILURES || error in TRANSIENT_ERRORS || code in TRANSIENT_CODES
    }

/**
 * Lets a failure handler of Knot ignore the failures of etcd that pass by themselves: an [EtcdException] whose
 * failure [isTransient], and one of a client that is closed, [EtcdFailure.Closed], which every call during a shutdown
 * meets.
 *
 * Every other [EtcdException] stays a recoverable failure that the handler reports, such as a permission that etcd
 * denies, an invalid request or a write whose outcome is unknown. No failure of etcd is fatal: none of them warrants
 * ending the process, so a rule of the application decides that, such as `fatal { cause -> ... }`.
 *
 * Such as `failures(scope) { classify { etcdFailures() } }`.
 *
 * @receiver the classification of the failure handler.
 * @since 2.0.0
 */
public fun FailureClassificationBuilder.etcdFailures() {
    ignore { cause -> cause is EtcdException && isPassing(cause.failure) }
}

private fun isPassing(failure: EtcdFailure): Boolean = failure.isTransient || failure == EtcdFailure.Closed
