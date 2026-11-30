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
import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.Limits
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.failure.StatusCode
import com.davils.kvant.core.internal.grpc.StreamEvent
import com.davils.kvant.core.internal.request.KeySpace
import com.davils.kvant.core.lease.LeaseGrant
import com.davils.kvant.core.lease.LeaseTimeToLive
import com.davils.kvant.core.lease.Leases
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.LeaseGrantRequestMessage
import com.davils.kvant.core.protocol.schema.LeaseGrantResponseMessage
import com.davils.kvant.core.protocol.schema.LeaseKeepAliveRequestMessage
import com.davils.kvant.core.protocol.schema.LeaseKeepAliveResponseMessage
import com.davils.kvant.core.protocol.schema.LeaseLeasesRequestMessage
import com.davils.kvant.core.protocol.schema.LeaseLeasesResponseMessage
import com.davils.kvant.core.protocol.schema.LeaseRevokeRequestMessage
import com.davils.kvant.core.protocol.schema.LeaseService
import com.davils.kvant.core.protocol.schema.LeaseStatusMessage
import com.davils.kvant.core.protocol.schema.LeaseTimeToLiveRequestMessage
import com.davils.kvant.core.protocol.schema.LeaseTimeToLiveResponseMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

private const val MILLIS_PER_SECOND: Long = 1000L

internal class LeaseClient(
    private val space: KeySpace,
    private val invoker: Invoker,
    private val keeper: LeaseKeeper,
) : Leases {
    override suspend fun grant(ttl: Duration, id: Long): LeaseGrant {
        val seconds = secondsOf(ttl)
        refuseUnless(seconds in 1L..Limits.MAX_LEASE_TTL_SECONDS && id >= 0L)
        val request = message(LeaseGrantRequestMessage) {
            set(LeaseGrantRequestMessage.TTL, seconds)
            set(LeaseGrantRequestMessage.ID, id)
        }
        val response = invoker.unary(UnaryCall(LeaseService.LEASE_GRANT, request, isWrite = true))
        return LeaseGrant(
            id = response.long(LeaseGrantResponseMessage.ID),
            ttl = response.long(LeaseGrantResponseMessage.TTL).seconds,
        )
    }

    override suspend fun revoke(id: Long) {
        val request = message(LeaseRevokeRequestMessage) { set(LeaseRevokeRequestMessage.ID, id) }
        invoker.unary(UnaryCall(LeaseService.LEASE_REVOKE, request, isWrite = true))
    }

    override suspend fun timeToLive(id: Long, isKeysReturned: Boolean): LeaseTimeToLive {
        val request = message(LeaseTimeToLiveRequestMessage) {
            set(LeaseTimeToLiveRequestMessage.ID, id)
            set(LeaseTimeToLiveRequestMessage.KEYS, isKeysReturned)
        }
        val response = invoker.unary(UnaryCall(LeaseService.LEASE_TIME_TO_LIVE, request, isWrite = false))
        val keys = response.byteStrings(LeaseTimeToLiveResponseMessage.KEYS).mapNotNull(space::strip)
        return LeaseTimeToLive(
            id = response.long(LeaseTimeToLiveResponseMessage.ID),
            remaining = response.long(LeaseTimeToLiveResponseMessage.TTL).seconds,
            granted = response.long(LeaseTimeToLiveResponseMessage.GRANTED_TTL).seconds,
            keysValues = keys,
        )
    }

    override suspend fun leases(): List<Long> {
        val response = invoker.unary(UnaryCall(LeaseService.LEASE_LEASES, message(LeaseLeasesRequestMessage), false))
        return response.messages(LeaseLeasesResponseMessage.LEASES).map { lease -> lease.long(LeaseStatusMessage.ID) }
    }

    override suspend fun keepAliveOnce(id: Long): Duration =
        withTimeoutOrNull(invoker.callTimeout) { renewedOnce(id) } ?: throw EtcdException(EtcdFailure.DeadlineExceeded)

    private suspend fun renewedOnce(id: Long): Duration {
        val opened = invoker.duplex(LeaseService.LEASE_KEEP_ALIVE, endpoint = null)
        try {
            opened.stream.request(1)
            opened.stream.send(
                invoker.encoded(message(LeaseKeepAliveRequestMessage) { set(LeaseKeepAliveRequestMessage.ID, id) }),
            )
            val event = opened.stream.inbox.receive()
            if (event is StreamEvent.Closed) {
                throw invoker.streamFailure(
                    failure = event.status.asException(event.trailers),
                    attempt = null,
                )
            }
            val ttl = (event as StreamEvent.Received).message.long(LeaseKeepAliveResponseMessage.TTL)
            if (ttl <= 0L) throw EtcdException(EtcdFailure.Server(ServerError.LEASE_NOT_FOUND, StatusCode.NOT_FOUND))
            return ttl.seconds
        } finally {
            opened.stream.cancel()
        }
    }

    override fun keepAlive(id: Long): Flow<Duration> = keeper.keepAlive(id)

    private companion object {
        fun secondsOf(ttl: Duration): Long {
            val millis = ttl.toLong(DurationUnit.MILLISECONDS)
            return (millis + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND
        }

        fun refuseUnless(isValid: Boolean) {
            if (!isValid) throw EtcdException(EtcdFailure.Refused(ClientViolationCodes.INVALID_REQUEST))
        }
    }
}
