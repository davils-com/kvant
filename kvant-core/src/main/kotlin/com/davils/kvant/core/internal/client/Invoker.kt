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

import com.davils.kollect.core.trace.SpanKind
import com.davils.kollect.core.trace.SpanOutcome
import com.davils.kontinuity.bulkhead.BulkheadFullException
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.budget.Deadline
import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.StatusCode
import com.davils.kvant.core.internal.grpc.StreamEvent
import com.davils.kvant.core.internal.grpc.openDuplex
import com.davils.kvant.core.internal.grpc.serverStreamCall
import com.davils.kvant.core.internal.grpc.unaryCall
import com.davils.kvant.core.internal.transport.Attempt
import com.davils.kvant.core.protocol.MalformedMessageException
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.Rpc
import com.davils.kvant.core.telemetry.ClientEvent
import io.grpc.CallOptions
import io.grpc.Metadata
import io.grpc.Status
import io.grpc.StatusException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.TimeSource

private const val API_VERSION: String = "3.5"
private const val TRUE: String = "true"
internal val TOKEN_KEY: Metadata.Key<String> = Metadata.Key.of("token", Metadata.ASCII_STRING_MARSHALLER)
private val LEADER_KEY: Metadata.Key<String> = Metadata.Key.of("hasleader", Metadata.ASCII_STRING_MARSHALLER)
private val VERSION_KEY: Metadata.Key<String> = Metadata.Key.of("client-api-version", Metadata.ASCII_STRING_MARSHALLER)

internal class Invoker(private val parts: InvokerParts) {
    @Volatile
    var tokens: TokenProvider = TokenProvider.of(
        com.davils.kvant.core.security.Authentication.None,
        { _, _ -> "" },
        parts.reporter,
    )

    val callTimeout: Duration get() = parts.timeouts.call

    val attemptTimeout: Duration get() = parts.timeouts.attempt

    val streamProbe: Duration get() = parts.timeouts.streamProbe

    private val connectTimeout: Duration get() = parts.timeouts.connect

    fun fault(endpoint: Endpoint, cause: Throwable) {
        parts.pool.fault(endpoint, cause)
    }

    suspend fun unary(call: UnaryCall): Message {
        val bytes = encoded(call.request)
        val started = TimeSource.Monotonic.markNow()
        val span = parts.reporter.tracer.start(call.rpc.fullName, SpanKind.Client)
        val deadline = Deadline.after(callTimeout)
        try {
            val response = guarded(isBulkheaded = call.isGated) {
                retried(call.rpc.fullName) { attempt ->
                    attemptOnce(
                        call = call,
                        bytes = bytes,
                        deadline = deadline,
                        number = attempt,
                    )
                }
            }
            parts.reporter.called(method = call.rpc.fullName, outcome = OUTCOME_OK, duration = started.elapsedNow())
            span.end(SpanOutcome.Ok)
            return response
        } catch (failure: EtcdException) {
            parts.reporter.called(
                method = call.rpc.fullName,
                outcome = outcomeOf(failure.failure),
                duration = started.elapsedNow(),
            )
            span.end(SpanOutcome.Error)
            throw failure
        }
    }

    fun serverStream(rpc: Rpc, request: Message, endpoint: Endpoint?): Flow<Message> = flow {
        val bytes = encoded(request)
        val attempt = acquired(endpoint, connectTimeout)
        val token = tokenFor(attempt)
        var isSettled = false
        try {
            val responses = serverStreamCall(
                channel = attempt.node.channel,
                method = parts.descriptors.of(rpc),
                request = bytes,
                options = CallOptions.DEFAULT,
                headers = headers(token),
            )
            emitAll(
                responses.catch { failure ->
                    if (failure !is StatusException) throw failure
                    isSettled = true
                    throw streamFailure(failure, attempt)
                },
            )
            isSettled = true
            attempt.succeeded()
        } finally {
            if (!isSettled) attempt.released()
        }
    }

    suspend fun duplex(rpc: Rpc, endpoint: Endpoint?): Opened {
        val attempt = acquired(endpoint, connectTimeout)
        val token = tokenFor(attempt)
        val stream = openDuplex(
            channel = attempt.node.channel,
            method = parts.descriptors.of(rpc),
            options = CallOptions.DEFAULT,
            headers = headers(token),
        )
        attempt.succeeded()
        return Opened(attempt.node.endpoint, stream, token)
    }

    fun encoded(message: Message): ByteArray {
        val bytes = try {
            parts.requests.encode(message)
        } catch (tooLarge: MalformedMessageException) {
            throw EtcdException(EtcdFailure.Refused(ClientViolationCodes.REQUEST_TOO_LARGE), tooLarge)
        }
        return bytes
    }

    fun closedFailure(closed: StreamEvent.Closed, token: String?): EtcdException? {
        val verdict = verdictOf(closed.status, isWrite = false)
        if (verdict.isTokenStale && token != null) tokens.invalidate(token)
        if (!isGivenUp(verdict.failure)) return null
        return EtcdException(verdict.failure, closed.status.asException(closed.trailers))
    }

    fun isGivenUp(failure: EtcdFailure): Boolean {
        val error = (failure as? EtcdFailure.Server)?.error
        val isUnrenewable = error != null && isStaleToken(error) && !tokens.isRenewable
        return isFinal(failure) || isUnrenewable
    }

    fun streamFailure(failure: StatusException, attempt: Attempt?): Throwable {
        val verdict = verdictOf(failure.status, isWrite = false)
        attempt?.settled(isFault = verdict.failure is EtcdFailure.Transport, cause = failure)
        return EtcdException(verdict.failure, failure)
    }

    private suspend fun attemptOnce(call: UnaryCall, bytes: ByteArray, deadline: Deadline, number: Int): Message {
        checkUsable(deadline)
        val attempt = parts.pool.acquire(call.endpoint, deadline.within(connectTimeout), call.isGated)
            ?: throw RetryableAttempt(EtcdFailure.Unreachable, null)
        val token = tokenOf(call, attempt)
        val options = optionsWithin(deadline, attempt, call.isWrite)
        var isSettled = false
        try {
            val response = unaryCall(
                channel = attempt.node.channel,
                method = parts.descriptors.of(call.rpc),
                request = bytes,
                options = options,
                headers = headers(token),
            )
            isSettled = true
            attempt.succeeded()
            return response
        } catch (failure: StatusException) {
            isSettled = true
            throw expiredOrNull(call = call, failure = failure, attempt = attempt, deadline = deadline, number = number)
                ?: judged(call = call, failure = failure, attempt = attempt, token = token, number = number)
        } finally {
            if (!isSettled) attempt.released()
        }
    }

    private fun optionsWithin(deadline: Deadline, attempt: Attempt, isWrite: Boolean): CallOptions {
        val remaining = deadline.remaining.inWholeMilliseconds
        if (remaining <= 0L) {
            attempt.released()
            throw EtcdException(EtcdFailure.DeadlineExceeded)
        }
        val bounded = remaining.takeIf { isWrite } ?: minOf(a = remaining, b = attemptTimeout.inWholeMilliseconds)
        return CallOptions.DEFAULT.withDeadlineAfter(bounded, TimeUnit.MILLISECONDS)
    }

    private fun expiredOrNull(
        call: UnaryCall,
        failure: StatusException,
        attempt: Attempt,
        deadline: Deadline,
        number: Int,
    ): Throwable? {
        val isAttemptExpired = failure.status.code == Status.Code.DEADLINE_EXCEEDED && !deadline.isExpired
        if (call.isWrite || !isAttemptExpired) return null
        parts.pool.suspect(attempt.node)
        attempt.failed(failure)
        val status = failure.status.code
        val code = StatusCode.of(status.value())
        parts.reporter.publish {
            ClientEvent.Retrying(
                client = parts.reporter.client,
                method = call.rpc.fullName,
                attempt = number,
                code = code,
            )
        }
        return RetryableAttempt(EtcdFailure.DeadlineExceeded, failure)
    }

    private fun checkUsable(deadline: Deadline) {
        if (parts.isClosed()) throw EtcdException(EtcdFailure.Closed)
        if (deadline.isExpired) throw EtcdException(EtcdFailure.DeadlineExceeded)
    }

    private suspend fun tokenOf(call: UnaryCall, attempt: Attempt): String? {
        if (!call.isAuthenticated) return null
        return tokenFor(attempt)
    }

    private fun judged(
        call: UnaryCall,
        failure: StatusException,
        attempt: Attempt,
        token: String?,
        number: Int,
    ): Throwable {
        val verdict = verdictOf(failure.status, call.isWrite)
        if (verdict.isTokenStale && token != null) tokens.invalidate(token)
        val code = StatusCode.of(failure.status.code.value())
        val isUnserved = verdict.isRetryable && !verdict.isTokenStale
        val isMemberFault = isUnserved || verdict.failure is EtcdFailure.Transport
        val method = call.rpc.fullName
        settled(attempt = attempt, isFault = isMemberFault, failure = failure, method = method)
        if (verdict.isRetryable) {
            parts.reporter.publish {
                ClientEvent.Retrying(client = parts.reporter.client, method = method, attempt = number, code = code)
            }
        }
        if (verdict.failure is EtcdFailure.OutcomeUnknown) {
            parts.reporter.publish { ClientEvent.OutcomeUnknown(parts.reporter.client, method, code) }
            parts.reporter.log.outcomeUnknown(method, code)
        }
        return verdict.thrown(failure)
    }

    private fun settled(attempt: Attempt, isFault: Boolean, failure: StatusException, method: String) {
        val electing = electionOf(failure.status) ?: return attempt.settled(isFault, failure)
        parts.reporter.log.electing(attempt.node.endpoint, method, electing)
        attempt.released()
    }

    private suspend fun tokenFor(attempt: Attempt): String? {
        var isFetched = false
        try {
            val token = tokens.current()
            isFetched = true
            return token
        } finally {
            if (!isFetched) attempt.released()
        }
    }

    private suspend fun acquired(endpoint: Endpoint?, timeout: Duration): Attempt {
        if (parts.isClosed()) throw EtcdException(EtcdFailure.Closed)
        return parts.pool.acquire(endpoint, timeout) ?: throw EtcdException(EtcdFailure.Unreachable)
    }

    private suspend fun <T> guarded(isBulkheaded: Boolean, block: suspend () -> T): T {
        val bulkhead = parts.bulkhead?.takeIf { isBulkheaded } ?: return block()
        return try {
            bulkhead.execute(block)
        } catch (full: BulkheadFullException) {
            throw EtcdException(EtcdFailure.Refused(ClientViolationCodes.TOO_MANY_CALLS), full)
        }
    }

    private suspend fun <T> retried(method: String, block: suspend (Int) -> T): T {
        var number = 0
        return try {
            parts.retry.execute {
                number += 1
                block(number)
            }
        } catch (exhausted: RetryableAttempt) {
            parts.reporter.log.retriesExhausted(method, number, exhausted.failure)
            throw EtcdException(exhausted.failure, exhausted.cause ?: exhausted)
        }
    }

    private fun headers(token: String?): Metadata {
        val headers = Metadata()
        headers.put(VERSION_KEY, API_VERSION)
        if (parts.isLeaderRequired) headers.put(LEADER_KEY, TRUE)
        token?.let { value -> headers.put(TOKEN_KEY, value) }
        return headers
    }
}
