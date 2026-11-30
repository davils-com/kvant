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
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.AuthEnableResponseMessage
import com.davils.kvant.core.protocol.schema.AuthRoleAddRequestMessage
import com.davils.kvant.core.protocol.schema.AuthRoleDeleteRequestMessage
import com.davils.kvant.core.protocol.schema.AuthRoleGetRequestMessage
import com.davils.kvant.core.protocol.schema.AuthRoleGetResponseMessage
import com.davils.kvant.core.protocol.schema.AuthRoleGrantPermissionRequestMessage
import com.davils.kvant.core.protocol.schema.AuthRoleListResponseMessage
import com.davils.kvant.core.protocol.schema.AuthRoleRevokePermissionRequestMessage
import com.davils.kvant.core.protocol.schema.AuthService
import com.davils.kvant.core.protocol.schema.AuthStatusResponseMessage
import com.davils.kvant.core.protocol.schema.AuthUserAddRequestMessage
import com.davils.kvant.core.protocol.schema.AuthUserChangePasswordRequestMessage
import com.davils.kvant.core.protocol.schema.AuthUserDeleteRequestMessage
import com.davils.kvant.core.protocol.schema.AuthUserGetRequestMessage
import com.davils.kvant.core.protocol.schema.AuthUserGetResponseMessage
import com.davils.kvant.core.protocol.schema.AuthUserGrantRoleRequestMessage
import com.davils.kvant.core.protocol.schema.AuthUserListResponseMessage
import com.davils.kvant.core.protocol.schema.AuthUserRevokeRoleRequestMessage
import com.davils.kvant.core.protocol.schema.AuthenticateRequestMessage
import com.davils.kvant.core.protocol.schema.AuthenticateResponseMessage

internal class FakeAuthAdmin(private val state: FakeState, private val member: FakeMember) {
    fun unary(): Map<Rpc, (Message, Caller) -> Any> = mapOf(
        AuthService.AUTHENTICATE to { request, _ -> authenticated(request) },
        AuthService.AUTH_ENABLE to { _, caller -> changed(caller) { state.auth.enable() } },
        AuthService.AUTH_DISABLE to { _, caller -> changed(caller) { state.auth.disable() } },
        AuthService.AUTH_STATUS to { _, _ -> status() },
        AuthService.USER_ADD to { request, caller -> userAdded(request, caller) },
        AuthService.USER_GET to { request, caller -> userRoles(request, caller) },
        AuthService.USER_LIST to { _, caller -> users(caller) },
        AuthService.USER_DELETE to { request, caller ->
            changed(
                caller,
            ) { state.auth.deleteUser(request.string(AuthUserDeleteRequestMessage.NAME)) }
        },
        AuthService.USER_CHANGE_PASSWORD to { request, caller -> passwordChanged(request, caller) },
        AuthService.USER_GRANT_ROLE to { request, caller -> roleGranted(request, caller) },
        AuthService.USER_REVOKE_ROLE to { request, caller -> roleRevoked(request, caller) },
        AuthService.ROLE_ADD to { request, caller ->
            changed(
                caller,
            ) { state.auth.addRole(request.string(AuthRoleAddRequestMessage.NAME)) }
        },
        AuthService.ROLE_GET to { request, caller -> rolePermissions(request, caller) },
        AuthService.ROLE_LIST to { _, caller -> roles(caller) },
        AuthService.ROLE_DELETE to { request, caller ->
            changed(
                caller,
            ) { state.auth.deleteRole(request.string(AuthRoleDeleteRequestMessage.ROLE)) }
        },
        AuthService.ROLE_GRANT_PERMISSION to { request, caller -> permissionGranted(request, caller) },
        AuthService.ROLE_REVOKE_PERMISSION to { request, caller -> permissionRevoked(request, caller) },
    )

    private fun authenticated(request: Message): Message {
        val token = state.auth.authenticate(
            user = request.string(AuthenticateRequestMessage.NAME),
            password = request.string(AuthenticateRequestMessage.PASSWORD),
        )
        return message(AuthenticateResponseMessage) {
            set(AuthenticateResponseMessage.HEADER, state.header(member.id))
            set(AuthenticateResponseMessage.TOKEN, token)
        }
    }

    private fun changed(caller: Caller, change: () -> Unit): Message {
        state.auth.checkAdmin(caller)
        change()
        return message(AuthEnableResponseMessage) { set(AuthEnableResponseMessage.HEADER, state.header(member.id)) }
    }

    private fun status(): Message = message(AuthStatusResponseMessage) {
        set(AuthStatusResponseMessage.HEADER, state.header(member.id))
        set(AuthStatusResponseMessage.ENABLED, state.auth.isEnabled)
        set(AuthStatusResponseMessage.AUTH_REVISION, state.auth.revision)
    }

    private fun userAdded(request: Message, caller: Caller): Message = changed(caller) {
        val password = request.string(AuthUserAddRequestMessage.PASSWORD).takeIf { it.isNotEmpty() }
        state.auth.addUser(name = request.string(AuthUserAddRequestMessage.NAME), password = password)
    }

    private fun userRoles(request: Message, caller: Caller): Message {
        state.auth.checkAdmin(caller)
        return message(AuthUserGetResponseMessage) {
            set(AuthUserGetResponseMessage.HEADER, state.header(member.id))
            addStrings(
                AuthUserGetResponseMessage.ROLES,
                state.auth.rolesOf(request.string(AuthUserGetRequestMessage.NAME)),
            )
        }
    }

    private fun users(caller: Caller): Message {
        state.auth.checkAdmin(caller)
        return message(AuthUserListResponseMessage) {
            set(AuthUserListResponseMessage.HEADER, state.header(member.id))
            addStrings(AuthUserListResponseMessage.USERS, state.auth.users)
        }
    }

    private fun passwordChanged(request: Message, caller: Caller): Message = changed(caller) {
        state.auth.changePassword(
            name = request.string(AuthUserChangePasswordRequestMessage.NAME),
            password = request.string(AuthUserChangePasswordRequestMessage.PASSWORD),
        )
    }

    private fun roleGranted(request: Message, caller: Caller): Message = changed(caller) {
        state.auth.grantRole(
            user = request.string(AuthUserGrantRoleRequestMessage.USER),
            role = request.string(AuthUserGrantRoleRequestMessage.ROLE),
        )
    }

    private fun roleRevoked(request: Message, caller: Caller): Message = changed(caller) {
        state.auth.revokeRole(
            user = request.string(AuthUserRevokeRoleRequestMessage.NAME),
            role = request.string(AuthUserRevokeRoleRequestMessage.ROLE),
        )
    }

    private fun rolePermissions(request: Message, caller: Caller): Message {
        state.auth.checkAdmin(caller)
        return message(AuthRoleGetResponseMessage) {
            set(AuthRoleGetResponseMessage.HEADER, state.header(member.id))
            addMessages(
                AuthRoleGetResponseMessage.PERM,
                state.auth.permissionsOf(request.string(AuthRoleGetRequestMessage.ROLE)),
            )
        }
    }

    private fun roles(caller: Caller): Message {
        state.auth.checkAdmin(caller)
        val names = state.auth.roles.keys
        return message(AuthRoleListResponseMessage) {
            set(AuthRoleListResponseMessage.HEADER, state.header(member.id))
            addStrings(AuthRoleListResponseMessage.ROLES, names.sorted())
        }
    }

    private fun permissionGranted(request: Message, caller: Caller): Message = changed(caller) {
        val permission = request.child(AuthRoleGrantPermissionRequestMessage.PERM)
            ?: throw FakeFailure.of(ServerError.PERMISSION_NOT_GIVEN)
        state.auth.grantPermission(
            name = request.string(AuthRoleGrantPermissionRequestMessage.NAME),
            permission = permission,
        )
    }

    private fun permissionRevoked(request: Message, caller: Caller): Message = changed(caller) {
        state.auth.revokePermission(
            name = request.string(AuthRoleRevokePermissionRequestMessage.ROLE),
            key = request.bytes(AuthRoleRevokePermissionRequestMessage.KEY),
            end = request.bytes(AuthRoleRevokePermissionRequestMessage.RANGE_END),
        )
    }
}
