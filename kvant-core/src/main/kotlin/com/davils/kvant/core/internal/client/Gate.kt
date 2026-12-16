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
import com.davils.kore.core.version.SemanticVersion
import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.config.VersionPolicy
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.internal.grpc.Descriptors
import com.davils.kvant.core.internal.grpc.unaryCall
import com.davils.kvant.core.internal.transport.EndpointPool
import com.davils.kvant.core.internal.transport.GateVerdict
import com.davils.kvant.core.internal.transport.Node
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.MessageCodec
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.MaintenanceService
import com.davils.kvant.core.protocol.schema.ResponseHeaderMessage
import com.davils.kvant.core.protocol.schema.StatusRequestMessage
import com.davils.kvant.core.protocol.schema.StatusResponseMessage
import com.davils.kvant.core.telemetry.ClientEvent
import io.grpc.CallOptions
import io.grpc.Metadata
import io.grpc.StatusException
import java.util.concurrent.TimeUnit
import kotlin.time.Duration

internal class Gate(
    private val policy: VersionPolicy,
    private val descriptors: Descriptors,
    private val requests: MessageCodec,
    private val reporter: Reporter,
    private val timeout: Duration,
    private val tokens: () -> TokenProvider,
) {
    private val request: ByteArray by lazy { requests.encode(message(StatusRequestMessage)) }

    suspend fun verdictOf(node: Node, pool: EndpointPool): GateVerdict? {
        val options = CallOptions.DEFAULT.withDeadlineAfter(timeout.inWholeMilliseconds, TimeUnit.MILLISECONDS)
        val provider = tokens()
        val token = provider.current()
        val headers = Metadata()
        token?.let { value -> headers.put(TOKEN_KEY, value) }
        val response = try {
            unaryCall(
                channel = node.channel,
                method = descriptors.of(MaintenanceService.STATUS),
                request = request,
                options = options,
                headers = headers,
            )
        } catch (expectedRefusal: StatusException) {
            val verdict = verdictOf(expectedRefusal.status, isWrite = false)
            val isStale = verdict.isTokenStale
            if (isStale && !provider.isRenewable) throw EtcdException(verdict.failure, expectedRefusal)
            if (isStale && token != null) provider.invalidate(token)
            null
        }
        return response?.let { status -> judged(node, pool, status) }
    }

    private fun judged(node: Node, pool: EndpointPool, response: Message): GateVerdict {
        val header = response.child(StatusResponseMessage.HEADER)
        node.memberId = header?.long(ResponseHeaderMessage.MEMBER_ID) ?: 0L
        led(pool, response.long(StatusResponseMessage.LEADER))
        val text = response.string(StatusResponseMessage.VERSION)
        val version = SemanticVersion.parseOrNull(text)
        val isOld = version == null || version < policy.minimum
        if (!isOld || !policy.isOlderRefused) return admitted(node, text)
        val code = ClientViolationCodes.VERSION_TOO_OLD
        reporter.publish { ClientEvent.EndpointRefused(reporter.client, node.endpoint, code) }
        reporter.log.refused(node.endpoint, code)
        return GateVerdict.REFUSED
    }

    private fun admitted(node: Node, version: String): GateVerdict {
        reporter.log.connected(node.endpoint, node.memberId, version)
        return GateVerdict.ADMITTED
    }

    private fun led(pool: EndpointPool, leader: Long) {
        val previous = pool.leader
        if (leader == 0L || leader == previous) return
        pool.leader = leader
        reporter.log.leaderChanged(previous, leader)
    }
}
