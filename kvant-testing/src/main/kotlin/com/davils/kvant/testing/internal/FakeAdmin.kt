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
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.Rpc
import com.davils.kvant.core.protocol.Schema
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.AlarmMemberMessage
import com.davils.kvant.core.protocol.schema.AlarmRequestMessage
import com.davils.kvant.core.protocol.schema.AlarmResponseMessage
import com.davils.kvant.core.protocol.schema.AuthRoleGetResponseMessage
import com.davils.kvant.core.protocol.schema.AuthRoleGrantPermissionRequestMessage
import com.davils.kvant.core.protocol.schema.AuthRoleListResponseMessage
import com.davils.kvant.core.protocol.schema.AuthRoleRevokePermissionRequestMessage
import com.davils.kvant.core.protocol.schema.AuthService
import com.davils.kvant.core.protocol.schema.AuthStatusResponseMessage
import com.davils.kvant.core.protocol.schema.AuthUserAddRequestMessage
import com.davils.kvant.core.protocol.schema.AuthUserChangePasswordRequestMessage
import com.davils.kvant.core.protocol.schema.AuthUserGetResponseMessage
import com.davils.kvant.core.protocol.schema.AuthUserGrantRoleRequestMessage
import com.davils.kvant.core.protocol.schema.AuthUserListResponseMessage
import com.davils.kvant.core.protocol.schema.AuthUserRevokeRoleRequestMessage
import com.davils.kvant.core.protocol.schema.AuthenticateRequestMessage
import com.davils.kvant.core.protocol.schema.AuthenticateResponseMessage
import com.davils.kvant.core.protocol.schema.ClusterService
import com.davils.kvant.core.protocol.schema.DowngradeRequestMessage
import com.davils.kvant.core.protocol.schema.HashKVResponseMessage
import com.davils.kvant.core.protocol.schema.LeaseGrantRequestMessage
import com.davils.kvant.core.protocol.schema.LeaseGrantResponseMessage
import com.davils.kvant.core.protocol.schema.LeaseLeasesResponseMessage
import com.davils.kvant.core.protocol.schema.LeaseRevokeRequestMessage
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
import com.davils.kvant.core.protocol.schema.MemberRemoveRequestMessage
import com.davils.kvant.core.protocol.schema.MemberUpdateRequestMessage
import com.davils.kvant.core.protocol.schema.MoveLeaderRequestMessage
import com.davils.kvant.core.protocol.schema.SnapshotResponseMessage
import com.davils.kvant.core.protocol.schema.StatusResponseMessage
import kotlinx.io.bytestring.ByteString
import java.security.MessageDigest
import kotlin.time.DurationUnit

private const val SNAPSHOT_CHUNK: Int = 4096
private const val ALARM_ACTIVATE: Long = 1L
private const val ALARM_DEACTIVATE: Long = 2L

internal class FakeAdmin(private val state: FakeState, private val member: FakeMember) {
    fun unary(): Map<Rpc, (Message, Caller) -> Any> = mapOf(
        LeaseService.LEASE_GRANT to { request, _ -> granted(request) },
        LeaseService.LEASE_REVOKE to { request, _ -> revoked(request) },
        LeaseService.LEASE_TIME_TO_LIVE to { request, _ -> timeToLive(request) },
        LeaseService.LEASE_LEASES to { _, _ -> leases() },
        ClusterService.MEMBER_LIST to { request, _ -> membersResponse(request.schema) },
        ClusterService.MEMBER_ADD to { request, caller -> added(request, caller) },
        ClusterService.MEMBER_REMOVE to { request, caller -> removed(request, caller) },
        ClusterService.MEMBER_UPDATE to { request, caller -> updated(request, caller) },
        ClusterService.MEMBER_PROMOTE to { request, caller -> promoted(request, caller) },
        MaintenanceService.STATUS to { _, _ -> status() },
        MaintenanceService.ALARM to { request, _ -> alarmed(request) },
        MaintenanceService.DEFRAGMENT to { _, caller -> headerOnly(MaintenanceService.DEFRAGMENT.response, caller) },
        MaintenanceService.HASH_KV to { _, _ -> hashed() },
        MaintenanceService.MOVE_LEADER to { request, caller -> movedLeader(request, caller) },
        MaintenanceService.DOWNGRADE to { request, caller -> downgraded(request, caller) },
        AuthService.AUTHENTICATE to { request, _ -> authenticated(request) },
        AuthService.AUTH_ENABLE to { _, caller -> authChanged(caller) { state.auth.enable() } },
        AuthService.AUTH_DISABLE to { _, caller -> authChanged(caller) { state.auth.disable() } },
        AuthService.AUTH_STATUS to { _, _ -> authStatus() },
        AuthService.USER_ADD to { request, caller -> userAdded(request, caller) },
        AuthService.USER_GET to { request, caller -> userRoles(request, caller) },
        AuthService.USER_LIST to { _, caller -> users(caller) },
        AuthService.USER_DELETE to { request, caller ->
            authChanged(
                caller,
            ) { state.auth.deleteUser(nameOf(request)) }
        },
        AuthService.USER_CHANGE_PASSWORD to { request, caller -> passwordChanged(request, caller) },
        AuthService.USER_GRANT_ROLE to { request, caller -> roleGranted(request, caller) },
        AuthService.USER_REVOKE_ROLE to { request, caller -> roleRevoked(request, caller) },
        AuthService.ROLE_ADD to { request, caller -> authChanged(caller) { state.auth.addRole(nameOf(request)) } },
        AuthService.ROLE_GET to { request, caller -> rolePermissions(request, caller) },
        AuthService.ROLE_LIST to { _, caller -> roles(caller) },
        AuthService.ROLE_DELETE to { request, caller ->
            authChanged(
                caller,
            ) { state.auth.deleteRole(roleOf(request)) }
        },
        AuthService.ROLE_GRANT_PERMISSION to { request, caller -> permissionGranted(request, caller) },
        AuthService.ROLE_REVOKE_PERMISSION to { request, caller -> permissionRevoked(request, caller) },
    )

    fun snapshot(caller: Caller): List<Message> {
        state.auth.checkAdmin(caller)
        val data = state.store.snapshot().joinToString(
            "\n",
        ) { version -> "${version.key.toByteArray().contentToString()}=${version.modRevision}" }
        val bytes = data.encodeToByteArray()
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val all = bytes + digest
        val chunks = all.toList().chunked(SNAPSHOT_CHUNK).map { chunk -> chunk.toByteArray() }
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
            request.long(LeaseGrantRequestMessage.TTL),
            request.long(LeaseGrantRequestMessage.ID),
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
        return headerOnly(LeaseService.LEASE_REVOKE.response, null)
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
                lease?.remaining?.toLong(DurationUnit.SECONDS)?.coerceAtLeast(0L) ?: -1L,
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

    private fun membersResponse(schema: Schema): Message {
        val response = if (schema === MemberAddRequestMessage) MemberAddResponseMessage else MemberListResponseMessage
        val field = response.fieldOrNull(if (response === MemberAddResponseMessage) 3 else 2) ?: error("members")
        return message(response) {
            set(response.fieldOrNull(1) ?: error("header"), state.header(member.id))
            addMessages(field, state.members.map(::memberOf))
        }
    }

    private fun added(request: Message, caller: Caller): Message {
        state.auth.checkAdmin(caller)
        val added = FakeMember(
            id = state.members.maxOf(FakeMember::id) + 1,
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
        return membersOf(ClusterService.MEMBER_REMOVE.response)
    }

    private fun updated(request: Message, caller: Caller): Message {
        state.auth.checkAdmin(caller)
        memberWith(
            request.long(MemberUpdateRequestMessage.ID),
        ).peerUrls = request.strings(MemberUpdateRequestMessage.PEER_URLS)
        return membersOf(ClusterService.MEMBER_UPDATE.response)
    }

    private fun promoted(request: Message, caller: Caller): Message {
        state.auth.checkAdmin(caller)
        val found = memberWith(request.long(MemberPromoteRequestMessage.ID))
        if (!found.isLearner) throw FakeFailure.of(ServerError.MEMBER_NOT_LEARNER)
        found.isLearner = false
        return membersOf(ClusterService.MEMBER_PROMOTE.response)
    }

    private fun status(): Message = message(StatusResponseMessage) {
        set(StatusResponseMessage.HEADER, state.header(member.id))
        set(StatusResponseMessage.VERSION, state.version)
        set(StatusResponseMessage.DB_SIZE, state.store.revision * SNAPSHOT_CHUNK)
        set(StatusResponseMessage.DB_SIZE_IN_USE, state.store.revision * SNAPSHOT_CHUNK)
        set(StatusResponseMessage.LEADER, state.leader)
        set(StatusResponseMessage.RAFT_INDEX, state.store.revision)
        set(StatusResponseMessage.RAFT_TERM, 1L)
        set(StatusResponseMessage.RAFT_APPLIED_INDEX, state.store.revision)
        addStrings(StatusResponseMessage.ERRORS, state.alarms.map { (_, type) -> "alarm:$type" })
    }

    private fun alarmed(request: Message): Message {
        val action = request.long(AlarmRequestMessage.ACTION)
        val pair = request.long(AlarmRequestMessage.MEMBER_ID) to request.long(AlarmRequestMessage.ALARM)
        if (action == ALARM_ACTIVATE) state.alarms += pair
        val affected = state.alarms.filter { alarm -> action != ALARM_DEACTIVATE || alarm == pair }
        if (action == ALARM_DEACTIVATE) state.alarms -= pair
        return message(AlarmResponseMessage) {
            set(AlarmResponseMessage.HEADER, state.header(member.id))
            addMessages(
                AlarmResponseMessage.ALARMS,
                affected.map { (id, type) ->
                message(AlarmMemberMessage) {
                    set(AlarmMemberMessage.MEMBER_ID, id)
                    set(AlarmMemberMessage.ALARM, type)
                }
            }
            )
        }
    }

    private fun hashed(): Message = message(HashKVResponseMessage) {
        set(HashKVResponseMessage.HEADER, state.header(member.id))
        set(
            HashKVResponseMessage.HASH,
            state.store
            .snapshot()
            .hashCode()
            .toLong() and 0xFFFF_FFFFL
        )
        set(HashKVResponseMessage.COMPACT_REVISION, state.store.compactRevision)
        set(HashKVResponseMessage.HASH_REVISION, state.store.revision)
    }

    private fun movedLeader(request: Message, caller: Caller): Message {
        state.auth.checkAdmin(caller)
        state.leader = memberWith(request.long(MoveLeaderRequestMessage.TARGET_ID)).id
        return headerOnly(MaintenanceService.MOVE_LEADER.response, null)
    }

    private fun downgraded(request: Message, caller: Caller): Message {
        state.auth.checkAdmin(caller)
        val response = MaintenanceService.DOWNGRADE.response
        return message(response) {
            set(response.fieldOrNull(1) ?: error("header"), state.header(member.id))
            set(response.fieldOrNull(2) ?: error("version"), request.string(DowngradeRequestMessage.VERSION))
        }
    }

    private fun authenticated(request: Message): Message {
        val token = state.auth.authenticate(
            request.string(AuthenticateRequestMessage.NAME),
            request.string(AuthenticateRequestMessage.PASSWORD),
        )
        return message(AuthenticateResponseMessage) {
            set(AuthenticateResponseMessage.HEADER, state.header(member.id))
            set(AuthenticateResponseMessage.TOKEN, token)
        }
    }

    private fun authChanged(caller: Caller, change: () -> Unit): Message {
        state.auth.checkAdmin(caller)
        change()
        return headerOnly(AuthService.AUTH_ENABLE.response, null)
    }

    private fun authStatus(): Message = message(AuthStatusResponseMessage) {
        set(AuthStatusResponseMessage.HEADER, state.header(member.id))
        set(AuthStatusResponseMessage.ENABLED, state.auth.isEnabled)
        set(AuthStatusResponseMessage.AUTH_REVISION, state.auth.revision)
    }

    private fun userAdded(request: Message, caller: Caller): Message = authChanged(caller) {
        val password = request.string(AuthUserAddRequestMessage.PASSWORD).takeIf { it.isNotEmpty() }
        state.auth.addUser(request.string(AuthUserAddRequestMessage.NAME), password)
    }

    private fun userRoles(request: Message, caller: Caller): Message {
        state.auth.checkAdmin(caller)
        return message(AuthUserGetResponseMessage) {
            set(AuthUserGetResponseMessage.HEADER, state.header(member.id))
            addStrings(AuthUserGetResponseMessage.ROLES, state.auth.rolesOf(nameOf(request)))
        }
    }

    private fun users(caller: Caller): Message {
        state.auth.checkAdmin(caller)
        return message(AuthUserListResponseMessage) {
            set(AuthUserListResponseMessage.HEADER, state.header(member.id))
            addStrings(AuthUserListResponseMessage.USERS, state.auth.users)
        }
    }

    private fun passwordChanged(request: Message, caller: Caller): Message = authChanged(caller) {
        state.auth.changePassword(
            request.string(AuthUserChangePasswordRequestMessage.NAME),
            request.string(AuthUserChangePasswordRequestMessage.PASSWORD),
        )
    }

    private fun roleGranted(request: Message, caller: Caller): Message = authChanged(caller) {
        state.auth.grantRole(
            request.string(AuthUserGrantRoleRequestMessage.USER),
            request.string(AuthUserGrantRoleRequestMessage.ROLE),
        )
    }

    private fun roleRevoked(request: Message, caller: Caller): Message = authChanged(caller) {
        state.auth.revokeRole(
            request.string(AuthUserRevokeRoleRequestMessage.NAME),
            request.string(AuthUserRevokeRoleRequestMessage.ROLE),
        )
    }

    private fun rolePermissions(request: Message, caller: Caller): Message {
        state.auth.checkAdmin(caller)
        return message(AuthRoleGetResponseMessage) {
            set(AuthRoleGetResponseMessage.HEADER, state.header(member.id))
            addMessages(AuthRoleGetResponseMessage.PERM, state.auth.permissionsOf(roleOf(request)))
        }
    }

    private fun roles(caller: Caller): Message {
        state.auth.checkAdmin(caller)
        return message(AuthRoleListResponseMessage) {
            set(AuthRoleListResponseMessage.HEADER, state.header(member.id))
            addStrings(
                AuthRoleListResponseMessage.ROLES,
                state.auth.roles.keys
                .sorted()
            )
        }
    }

    private fun permissionGranted(request: Message, caller: Caller): Message = authChanged(caller) {
        val permission = request.child(
            AuthRoleGrantPermissionRequestMessage.PERM,
        ) ?: throw FakeFailure.of(ServerError.PERMISSION_NOT_GIVEN)
        state.auth.grantPermission(request.string(AuthRoleGrantPermissionRequestMessage.NAME), permission)
    }

    private fun permissionRevoked(request: Message, caller: Caller): Message = authChanged(caller) {
        state.auth.revokePermission(
            request.string(AuthRoleRevokePermissionRequestMessage.ROLE),
            request.bytes(AuthRoleRevokePermissionRequestMessage.KEY),
            request.bytes(AuthRoleRevokePermissionRequestMessage.RANGE_END),
        )
    }

    private fun headerOnly(schema: Schema, caller: Caller?): Message {
        caller?.let(state.auth::checkAdmin)
        return message(schema) { set(schema.fieldOrNull(1) ?: error("header"), state.header(member.id)) }
    }

    private fun membersOf(schema: Schema): Message = message(schema) {
        set(schema.fieldOrNull(1) ?: error("header"), state.header(member.id))
        addMessages(schema.fieldOrNull(2) ?: error("members"), state.members.map(::memberOf))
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

    private fun nameOf(request: Message): String = request.string(request.schema.fieldOrNull(1) ?: error("name"))

    private fun roleOf(request: Message): String = nameOf(request)
}
