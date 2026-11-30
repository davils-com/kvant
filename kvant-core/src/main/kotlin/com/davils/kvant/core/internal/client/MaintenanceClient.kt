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
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.internal.mapping.headerOf
import com.davils.kvant.core.internal.mapping.malformed
import com.davils.kvant.core.maintenance.Alarm
import com.davils.kvant.core.maintenance.AlarmType
import com.davils.kvant.core.maintenance.DatabaseUsage
import com.davils.kvant.core.maintenance.DowngradeAction
import com.davils.kvant.core.maintenance.HashKvResult
import com.davils.kvant.core.maintenance.Maintenance
import com.davils.kvant.core.maintenance.RaftProgress
import com.davils.kvant.core.maintenance.ServerStatus
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.AlarmMemberMessage
import com.davils.kvant.core.protocol.schema.AlarmRequestMessage
import com.davils.kvant.core.protocol.schema.AlarmResponseMessage
import com.davils.kvant.core.protocol.schema.DefragmentRequestMessage
import com.davils.kvant.core.protocol.schema.DowngradeRequestMessage
import com.davils.kvant.core.protocol.schema.DowngradeResponseMessage
import com.davils.kvant.core.protocol.schema.HashKVRequestMessage
import com.davils.kvant.core.protocol.schema.HashKVResponseMessage
import com.davils.kvant.core.protocol.schema.MaintenanceService
import com.davils.kvant.core.protocol.schema.MoveLeaderRequestMessage
import com.davils.kvant.core.protocol.schema.SnapshotRequestMessage
import com.davils.kvant.core.protocol.schema.SnapshotResponseMessage
import com.davils.kvant.core.protocol.schema.StatusRequestMessage
import com.davils.kvant.core.protocol.schema.StatusResponseMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.io.bytestring.ByteString

private const val ALARM_GET: Long = 0L
private const val ALARM_DEACTIVATE: Long = 2L

internal class MaintenanceClient(private val invoker: Invoker, private val maxSnapshotBytes: Long) : Maintenance {
    override suspend fun status(endpoint: Endpoint?): ServerStatus {
        val response = invoker.unary(
            UnaryCall(
                rpc = MaintenanceService.STATUS,
                request = message(StatusRequestMessage),
                isWrite = false,
                endpoint = endpoint,
            ),
        )
        return statusOf(response)
    }

    override suspend fun alarms(): List<Alarm> = alarmed(
        message(AlarmRequestMessage) { set(AlarmRequestMessage.ACTION, ALARM_GET) },
        isWrite = false,
    )

    override suspend fun disarm(alarm: Alarm): List<Alarm> {
        val request = message(AlarmRequestMessage) {
            set(AlarmRequestMessage.ACTION, ALARM_DEACTIVATE)
            set(AlarmRequestMessage.MEMBER_ID, alarm.memberId)
            set(AlarmRequestMessage.ALARM, alarm.type.number)
        }
        return alarmed(request, isWrite = true)
    }

    override suspend fun defragment(endpoint: Endpoint) {
        val request = message(DefragmentRequestMessage)
        invoker.unary(
            UnaryCall(rpc = MaintenanceService.DEFRAGMENT, request = request, isWrite = true, endpoint = endpoint),
        )
    }

    override suspend fun hashKv(endpoint: Endpoint, revision: Long): HashKvResult {
        val request = message(HashKVRequestMessage) { set(HashKVRequestMessage.REVISION, revision) }
        val response = invoker.unary(
            UnaryCall(rpc = MaintenanceService.HASH_KV, request = request, isWrite = false, endpoint = endpoint),
        )
        return HashKvResult(
            header = headerOf(response.child(HashKVResponseMessage.HEADER)),
            hash = response.long(HashKVResponseMessage.HASH),
            compactRevision = response.long(HashKVResponseMessage.COMPACT_REVISION),
            hashRevision = response.long(HashKVResponseMessage.HASH_REVISION),
        )
    }

    override fun snapshot(endpoint: Endpoint?): Flow<ByteString> = flow {
        val digest = SnapshotDigest(maxSnapshotBytes)
        invoker.serverStream(MaintenanceService.SNAPSHOT, message(SnapshotRequestMessage), endpoint).collect { chunk ->
            val blob = chunk.bytes(SnapshotResponseMessage.BLOB)
            digest.update(blob.toByteArray())
            emit(blob)
        }
        digest.verify()
    }

    override suspend fun moveLeader(targetId: Long) {
        val request = message(MoveLeaderRequestMessage) { set(MoveLeaderRequestMessage.TARGET_ID, targetId) }
        invoker.unary(UnaryCall(MaintenanceService.MOVE_LEADER, request, isWrite = true))
    }

    override suspend fun downgrade(action: DowngradeAction, version: String): String {
        val request = message(DowngradeRequestMessage) {
            set(DowngradeRequestMessage.ACTION, action.number)
            set(DowngradeRequestMessage.VERSION, version)
        }
        val response = invoker.unary(UnaryCall(MaintenanceService.DOWNGRADE, request, isWrite = true))
        return response.string(DowngradeResponseMessage.VERSION)
    }

    private suspend fun alarmed(request: Message, isWrite: Boolean): List<Alarm> {
        val response = invoker.unary(UnaryCall(MaintenanceService.ALARM, request, isWrite = isWrite))
        return response.messages(AlarmResponseMessage.ALARMS).map { alarm ->
            Alarm(
                memberId = alarm.long(AlarmMemberMessage.MEMBER_ID),
                type = AlarmType.of(alarm.long(AlarmMemberMessage.ALARM)) ?: malformed(),
            )
        }
    }

    internal companion object {
        fun statusOf(response: Message): ServerStatus = ServerStatus(
            header = headerOf(response.child(StatusResponseMessage.HEADER)),
            version = response.string(StatusResponseMessage.VERSION),
            storageVersion = response.string(StatusResponseMessage.STORAGE_VERSION),
            database = DatabaseUsage(
                size = response.long(StatusResponseMessage.DB_SIZE),
                inUse = response.long(StatusResponseMessage.DB_SIZE_IN_USE),
                quota = response.long(StatusResponseMessage.DB_SIZE_QUOTA),
            ),
            raft = RaftProgress(
                index = response.long(StatusResponseMessage.RAFT_INDEX),
                term = response.long(StatusResponseMessage.RAFT_TERM),
                appliedIndex = response.long(StatusResponseMessage.RAFT_APPLIED_INDEX),
            ),
            leader = response.long(StatusResponseMessage.LEADER),
            errorsValues = response.strings(StatusResponseMessage.ERRORS),
            isLearner = response.bool(StatusResponseMessage.IS_LEARNER),
        )
    }
}
