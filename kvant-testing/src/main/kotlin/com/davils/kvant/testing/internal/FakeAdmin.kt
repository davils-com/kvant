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

package com.davils.kvant.testing.internal

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.protocol.Field
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.Rpc
import com.davils.kvant.core.protocol.Schema
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.AlarmMemberMessage
import com.davils.kvant.core.protocol.schema.AlarmRequestMessage
import com.davils.kvant.core.protocol.schema.AlarmResponseMessage
import com.davils.kvant.core.protocol.schema.ClusterService
import com.davils.kvant.core.protocol.schema.DefragmentResponseMessage
import com.davils.kvant.core.protocol.schema.DowngradeRequestMessage
import com.davils.kvant.core.protocol.schema.DowngradeResponseMessage
import com.davils.kvant.core.protocol.schema.HashKVRequestMessage
import com.davils.kvant.core.protocol.schema.HashKVResponseMessage
import com.davils.kvant.core.protocol.schema.LeaseGrantRequestMessage
import com.davils.kvant.core.protocol.schema.LeaseGrantResponseMessage
import com.davils.kvant.core.protocol.schema.LeaseLeasesResponseMessage
import com.davils.kvant.core.protocol.schema.LeaseRevokeRequestMessage
import com.davils.kvant.core.protocol.schema.LeaseRevokeResponseMessage
import com.davils.kvant.core.protocol.schema.LeaseService
import com.davils.kvant.core.protocol.schema.LeaseStatusMessage
import com.davils.kvant.core.protocol.schema.LeaseTimeToLiveRequestMessage
import com.davils.kvant.core.protocol.schema.LeaseTimeToLiveResponseMessage
import com.davils.kvant.core.protocol.schema.MaintenanceService
import com.davils.kvant.core.protocol.schema.MemberAddRequestMessage
import com.davils.kvant.core.protocol.schema.MemberAddResponseMessage
import com.davils.kvant.core.protocol.schema.MemberListResponseMessage
import com.davils.kvant.core.protocol.schema.MemberMessage
import com.davils.kvant.core.protocol.schema.MemberPromoteRequestMessage
import com.davils.kvant.core.protocol.schema.MemberPromoteResponseMessage
import com.davils.kvant.core.protocol.schema.MemberRemoveRequestMessage
import com.davils.kvant.core.protocol.schema.MemberRemoveResponseMessage
import com.davils.kvant.core.protocol.schema.MemberUpdateRequestMessage
import com.davils.kvant.core.protocol.schema.MemberUpdateResponseMessage
import com.davils.kvant.core.protocol.schema.MoveLeaderRequestMessage
import com.davils.kvant.core.protocol.schema.MoveLeaderResponseMessage
import com.davils.kvant.core.protocol.schema.SnapshotResponseMessage
import com.davils.kvant.core.protocol.schema.StatusResponseMessage
import kotlinx.io.bytestring.ByteString
import java.security.MessageDigest
import kotlin.time.DurationUnit

private const val SNAPSHOT_CHUNK: Int = 4096
private const val ALARM_DEACTIVATE: Long = 2L
private const val UINT32_MASK: Long = 0xFFFF_FFFFL
private const val SNAPSHOT_HEADER: String = "kvant etcd in memory, snapshot\n"

internal class FakeAdmin(private val state: FakeState, private val member: FakeMember) {
    private val auth: FakeAuthAdmin = FakeAuthAdmin(state, member)

    fun unary(): Map<Rpc, (Message, Caller) -> Any> = auth.unary() +
        mapOf(
            LeaseService.LEASE_GRANT to { request, _ -> granted(request) },
            LeaseService.LEASE_REVOKE to { request, _ -> revoked(request) },
            LeaseService.LEASE_TIME_TO_LIVE to { request, _ -> timeToLive(request) },
            LeaseService.LEASE_LEASES to { _, _ -> leases() },
            ClusterService.MEMBER_LIST to { _, _ -> membersResponse() },
            ClusterService.MEMBER_ADD to { request, caller -> added(request, caller) },
            ClusterService.MEMBER_REMOVE to { request, caller -> removed(request, caller) },
            ClusterService.MEMBER_UPDATE to { request, caller -> updated(request, caller) },
            ClusterService.MEMBER_PROMOTE to { request, caller -> promoted(request, caller) },
            MaintenanceService.STATUS to { _, caller -> status(caller) },
            MaintenanceService.ALARM to { request, _ -> alarmed(request) },
            MaintenanceService.DEFRAGMENT to { _, caller -> defragmented(caller) },
            MaintenanceService.HASH_KV to { request, _ -> hashed(request) },
            MaintenanceService.MOVE_LEADER to { request, caller -> movedLeader(request, caller) },
            MaintenanceService.DOWNGRADE to { request, caller -> downgraded(request, caller) },
        )

    fun snapshot(caller: Caller): List<Message> {
        state.auth.checkAdmin(caller)
        val data = state.store.snapshot().joinToString(
            separator = "\n",
            prefix = SNAPSHOT_HEADER,
            transform = ::entryOf,
        )
        val bytes = data.encodeToByteArray()
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val all = bytes + digest
        val chunks = (all.indices step SNAPSHOT_CHUNK).map { start ->
            all.copyOfRange(fromIndex = start, toIndex = minOf(a = start + SNAPSHOT_CHUNK, b = all.size))
        }
        return chunks.mapIndexed { index, chunk ->
            message(SnapshotResponseMessage) {
                set(SnapshotResponseMessage.HEADER, state.header(member.id))
                set(SnapshotResponseMessage.REMAINING_BYTES, all.size.toLong() - (index + 1L) * SNAPSHOT_CHUNK)
                set(SnapshotResponseMessage.BLOB, ByteString(chunk))
            }
        }
    }

    private fun granted(request: Message): Message {
        val lease = state.leases.grant(
            ttl = request.long(LeaseGrantRequestMessage.TTL),
            requested = request.long(LeaseGrantRequestMessage.ID),
        )
        return message(LeaseGrantResponseMessage) {
            set(LeaseGrantResponseMessage.HEADER, state.header(member.id))
            set(LeaseGrantResponseMessage.ID, lease.id)
            set(LeaseGrantResponseMessage.TTL, lease.granted)
        }
    }

    private fun revoked(request: Message): Message {
        val lease = state.leases.remove(
            request.long(LeaseRevokeRequestMessage.ID),
        ) ?: throw FakeFailure.of(ServerError.LEASE_NOT_FOUND)
        state.revoked(lease)
        return headerOnly(LeaseRevokeResponseMessage, LeaseRevokeResponseMessage.HEADER)
    }

    private fun timeToLive(request: Message): Message {
        val id = request.long(LeaseTimeToLiveRequestMessage.ID)
        val lease = state.leases.find(id)
        val isKeysReturned = request.bool(LeaseTimeToLiveRequestMessage.KEYS)
        return message(LeaseTimeToLiveResponseMessage) {
            set(LeaseTimeToLiveResponseMessage.HEADER, state.header(member.id))
            set(LeaseTimeToLiveResponseMessage.ID, id)
            set(
                LeaseTimeToLiveResponseMessage.TTL,
                lease?.run { remaining.toLong(DurationUnit.SECONDS).coerceAtLeast(0L) } ?: -1L,
            )
            set(LeaseTimeToLiveResponseMessage.GRANTED_TTL, lease?.granted ?: 0L)
            if (isKeysReturned) {
                addBytes(
                    LeaseTimeToLiveResponseMessage.KEYS,
                    lease?.keys.orEmpty().sortedWith(Keys.ORDER),
                )
            }
        }
    }

    private fun leases(): Message = message(LeaseLeasesResponseMessage) {
        set(LeaseLeasesResponseMessage.HEADER, state.header(member.id))
        addMessages(
            LeaseLeasesResponseMessage.LEASES,
            state.leases.ids.map { id -> message(LeaseStatusMessage) { set(LeaseStatusMessage.ID, id) } },
        )
    }

    private fun membersResponse(): Message = membersOf(
        schema = MemberListResponseMessage,
        header = MemberListResponseMessage.HEADER,
        members = MemberListResponseMessage.MEMBERS,
    )

    private fun added(request: Message, caller: Caller): Message {
        state.auth.checkAdmin(caller)
        val highest = state.members.fold(initial = 0L) { found, member -> maxOf(a = found, b = member.id) }
        val added = FakeMember(
            id = highest + 1,
            name = "",
            peerUrls = request.strings(MemberAddRequestMessage.PEER_URLS),
            clientUrls = emptyList(),
            isLearner = request.bool(MemberAddRequestMessage.IS_LEARNER),
        )
        state.members += added
        return message(MemberAddResponseMessage) {
            set(MemberAddResponseMessage.HEADER, state.header(member.id))
            set(MemberAddResponseMessage.MEMBER, memberOf(added))
            addMessages(MemberAddResponseMessage.MEMBERS, state.members.map(::memberOf))
        }
    }

    private fun removed(request: Message, caller: Caller): Message {
        state.auth.checkAdmin(caller)
        val found = memberWith(request.long(MemberRemoveRequestMessage.ID))
        state.members -= found
        return membersOf(
            schema = MemberRemoveResponseMessage,
            header = MemberRemoveResponseMessage.HEADER,
            members = MemberRemoveResponseMessage.MEMBERS,
        )
    }

    private fun updated(request: Message, caller: Caller): Message {
        state.auth.checkAdmin(caller)
        memberWith(
            request.long(MemberUpdateRequestMessage.ID),
        ).peerUrls = request.strings(MemberUpdateRequestMessage.PEER_URLS)
        return membersOf(
            schema = MemberUpdateResponseMessage,
            header = MemberUpdateResponseMessage.HEADER,
            members = MemberUpdateResponseMessage.MEMBERS,
        )
    }

    private fun promoted(request: Message, caller: Caller): Message {
        state.auth.checkAdmin(caller)
        val found = memberWith(request.long(MemberPromoteRequestMessage.ID))
        if (!found.isLearner) throw FakeFailure.of(ServerError.MEMBER_NOT_LEARNER)
        found.isLearner = false
        return membersOf(
            schema = MemberPromoteResponseMessage,
            header = MemberPromoteResponseMessage.HEADER,
            members = MemberPromoteResponseMessage.MEMBERS,
        )
    }

    private fun status(caller: Caller): Message {
        state.auth.userOf(caller)
        return statusResponse()
    }

    private fun statusResponse(): Message = message(StatusResponseMessage) {
        set(StatusResponseMessage.HEADER, state.header(member.id))
        set(StatusResponseMessage.VERSION, state.version)
        set(StatusResponseMessage.DB_SIZE, state.store.revision * SNAPSHOT_CHUNK)
        set(StatusResponseMessage.DB_SIZE_IN_USE, state.store.revision * SNAPSHOT_CHUNK)
        set(StatusResponseMessage.LEADER, state.leader)
        set(StatusResponseMessage.RAFT_INDEX, state.store.revision)
        set(StatusResponseMessage.RAFT_TERM, 1L)
        set(StatusResponseMessage.RAFT_APPLIED_INDEX, state.store.revision)
        addStrings(StatusResponseMessage.ERRORS, state.alarms.map { [_, type] -> "alarm:$type" })
    }

    private fun alarmed(request: Message): Message {
        val action = request.long(AlarmRequestMessage.ACTION)
        val pair = request.long(AlarmRequestMessage.MEMBER_ID) to request.long(AlarmRequestMessage.ALARM)
        val isDisarming = action == ALARM_DEACTIVATE
        val affected = state.alarms.intersect(setOf(pair).takeIf { isDisarming } ?: state.alarms.toSet()).toList()
        if (isDisarming) state.alarms -= pair
        return message(AlarmResponseMessage) {
            set(AlarmResponseMessage.HEADER, state.header(member.id))
            addMessages(
                AlarmResponseMessage.ALARMS,
                affected.map { [id, type] ->
                    message(AlarmMemberMessage) {
                        set(AlarmMemberMessage.MEMBER_ID, id)
                        set(AlarmMemberMessage.ALARM, type)
                    }
                },
            )
        }
    }

    private fun hashed(request: Message): Message {
        val store = state.store
        val revision = request.long(HashKVRequestMessage.REVISION).takeIf { it > 0L } ?: store.revision
        if (revision > store.revision) throw FakeFailure.of(ServerError.FUTURE_REVISION)
        if (revision < store.compactRevision) throw FakeFailure.of(ServerError.COMPACTED)
        val entries = store.snapshot(at = revision).joinToString(separator = "\n", transform = ::entryOf)
        return message(HashKVResponseMessage) {
            set(HashKVResponseMessage.HEADER, state.header(member.id))
            set(HashKVResponseMessage.HASH, entries.hashCode().toLong() and UINT32_MASK)
            set(HashKVResponseMessage.COMPACT_REVISION, store.compactRevision)
            set(HashKVResponseMessage.HASH_REVISION, revision)
        }
    }

    private fun entryOf(version: Version): String {
        val key = version.key.toByteArray()
        val value = version.value.toByteArray()
        return "${key.contentToString()}@${version.modRevision}=${value.contentToString()}"
    }

    private fun movedLeader(request: Message, caller: Caller): Message {
        state.auth.checkAdmin(caller)
        state.leader = memberWith(request.long(MoveLeaderRequestMessage.TARGET_ID)).id
        return headerOnly(MoveLeaderResponseMessage, MoveLeaderResponseMessage.HEADER)
    }

    private fun downgraded(request: Message, caller: Caller): Message {
        state.auth.checkAdmin(caller)
        return message(DowngradeResponseMessage) {
            set(DowngradeResponseMessage.HEADER, state.header(member.id))
            set(DowngradeResponseMessage.VERSION, request.string(DowngradeRequestMessage.VERSION))
        }
    }

    private fun defragmented(caller: Caller): Message {
        state.auth.checkAdmin(caller)
        return headerOnly(DefragmentResponseMessage, DefragmentResponseMessage.HEADER)
    }

    private fun headerOnly(schema: Schema, header: Field): Message = message(schema) {
        set(header, state.header(member.id))
    }

    private fun membersOf(schema: Schema, header: Field, members: Field): Message = message(schema) {
        set(header, state.header(member.id))
        addMessages(members, state.members.map(::memberOf))
    }

    private fun memberWith(id: Long): FakeMember =
        state.members.firstOrNull { candidate -> candidate.id == id } ?: throw FakeFailure.of(
            ServerError.MEMBER_NOT_FOUND,
        )

    private fun memberOf(found: FakeMember): Message = message(MemberMessage) {
        set(MemberMessage.ID, found.id)
        set(MemberMessage.NAME, found.name)
        addStrings(MemberMessage.PEER_URLS, found.peerUrls)
        addStrings(MemberMessage.CLIENT_URLS, found.clientUrls)
        set(MemberMessage.IS_LEARNER, found.isLearner)
    }
}
