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

package com.davils.kvant.core.internal.client

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.failure.StatusCode
import com.davils.kvant.core.protocol.MalformedMessageException
import io.grpc.Status

private val AUTH_ERRORS: Set<ServerError> = setOf(ServerError.INVALID_AUTH_TOKEN, ServerError.AUTH_OLD_REVISION)

private val LOST_IN_FLIGHT: Set<ServerError> = setOf(
    ServerError.LEADER_CHANGED,
    ServerError.STOPPED,
    ServerError.TIMEOUT,
    ServerError.TIMEOUT_DUE_TO_LEADER_FAIL,
    ServerError.TIMEOUT_DUE_TO_CONNECTION_LOST,
    ServerError.CANCELED,
    ServerError.DEADLINE_EXCEEDED,
)

private val ELECTIONS: Set<ServerError> = setOf(
    ServerError.NO_LEADER,
    ServerError.LEADER_CHANGED,
    ServerError.TIMEOUT_DUE_TO_LEADER_FAIL,
)

private val READ_TRANSPORT_RETRIES: Set<StatusCode> = setOf(StatusCode.UNAVAILABLE, StatusCode.UNKNOWN)

internal fun isStaleToken(error: ServerError): Boolean = error in AUTH_ERRORS

internal fun electionOf(status: Status): ServerError? =
    ServerError.of(status.description.orEmpty()).takeIf { error -> error in ELECTIONS }

internal fun isFinal(failure: EtcdFailure): Boolean {
    val error = (failure as? EtcdFailure.Server)?.error ?: return false
    val isRepeatable = error.isRefusedBeforeApply || error in LOST_IN_FLIGHT || error in AUTH_ERRORS
    return !isRepeatable
}

internal fun verdictOf(status: Status, isWrite: Boolean): Verdict {
    val code = StatusCode.of(status.code.value())
    val error = ServerError.of(status.description.orEmpty())
    val causes = generateSequence(status.cause) { cause -> cause.cause }
    if (causes.any { cause -> cause is MalformedMessageException }) return malformedVerdict(code, isWrite)
    return serverVerdict(error, code, isWrite) ?: transportVerdict(code, isWrite)
}

private fun malformedVerdict(code: StatusCode, isWrite: Boolean): Verdict =
    Verdict(lostOr(EtcdFailure.Malformed, code, isWrite), isRetryable = false, isTokenStale = false)

private fun serverVerdict(error: ServerError, code: StatusCode, isWrite: Boolean): Verdict? {
    if (error == ServerError.UNRECOGNIZED) return null
    val server = EtcdFailure.Server(error, code)
    val isStale = error in AUTH_ERRORS
    val isLost = error in LOST_IN_FLIGHT
    val isRepeatableRead = isLost && !isWrite
    val isRetryable = error.isRefusedBeforeApply || isRepeatableRead
    val failure: EtcdFailure = server.takeUnless { isLost && isWrite } ?: EtcdFailure.OutcomeUnknown(code)
    return Verdict(failure, isRetryable = isRetryable, isTokenStale = isStale)
}

private fun transportVerdict(code: StatusCode, isWrite: Boolean): Verdict {
    if (code == StatusCode.DEADLINE_EXCEEDED) {
        return Verdict(lostOr(EtcdFailure.DeadlineExceeded, code, isWrite), isRetryable = false, isTokenStale = false)
    }
    val isRetryable = !isWrite && code in READ_TRANSPORT_RETRIES
    return Verdict(lostOr(EtcdFailure.Transport(code), code, isWrite), isRetryable = isRetryable, isTokenStale = false)
}

private fun lostOr(failure: EtcdFailure, code: StatusCode, isWrite: Boolean): EtcdFailure {
    if (!isWrite || code == StatusCode.UNIMPLEMENTED) return failure
    return EtcdFailure.OutcomeUnknown(code)
}
