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
import com.davils.kvant.core.auth.Permission
import com.davils.kvant.core.auth.PermissionBuilder
import com.davils.kvant.core.auth.PermissionType
import com.davils.kvant.core.auth.Roles
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.AuthRoleAddRequestMessage
import com.davils.kvant.core.protocol.schema.AuthRoleDeleteRequestMessage
import com.davils.kvant.core.protocol.schema.AuthRoleGetRequestMessage
import com.davils.kvant.core.protocol.schema.AuthRoleGetResponseMessage
import com.davils.kvant.core.protocol.schema.AuthRoleGrantPermissionRequestMessage
import com.davils.kvant.core.protocol.schema.AuthRoleListRequestMessage
import com.davils.kvant.core.protocol.schema.AuthRoleListResponseMessage
import com.davils.kvant.core.protocol.schema.AuthRoleRevokePermissionRequestMessage
import com.davils.kvant.core.protocol.schema.AuthService
import com.davils.kvant.core.protocol.schema.PermissionMessage
import kotlinx.io.bytestring.ByteString

internal class RolesClient(private val calls: AuthCalls) : Roles {
    override suspend fun add(name: String) {
        calls.write(
            AuthService.ROLE_ADD,
            message(AuthRoleAddRequestMessage) { set(AuthRoleAddRequestMessage.NAME, AuthCalls.checked(name)) },
        )
    }

    override suspend fun permissions(name: String): List<Permission> {
        val request = message(
            AuthRoleGetRequestMessage,
        ) { set(AuthRoleGetRequestMessage.ROLE, AuthCalls.checked(name)) }
        val response = calls.read(AuthService.ROLE_GET, request)
        return response.messages(AuthRoleGetResponseMessage.PERM).map(AuthCalls::permissionOf)
    }

    override suspend fun list(): List<String> {
        val response = calls.read(AuthService.ROLE_LIST, message(AuthRoleListRequestMessage))
        return response.strings(AuthRoleListResponseMessage.ROLES)
    }

    override suspend fun delete(name: String) {
        calls.write(
            AuthService.ROLE_DELETE,
            message(AuthRoleDeleteRequestMessage) { set(AuthRoleDeleteRequestMessage.ROLE, AuthCalls.checked(name)) },
        )
    }

    override suspend fun grantPermission(
        role: String,
        type: PermissionType,
        key: ByteString,
        configure: PermissionBuilder.() -> Unit,
    ) {
        val end = AuthCalls.rangeEndOf(key, configure)
        val permission = message(PermissionMessage) {
            set(PermissionMessage.PERM_TYPE, type.number)
            set(PermissionMessage.KEY, key)
            set(PermissionMessage.RANGE_END, end)
        }
        val request = message(AuthRoleGrantPermissionRequestMessage) {
            set(AuthRoleGrantPermissionRequestMessage.NAME, AuthCalls.checked(role))
            set(AuthRoleGrantPermissionRequestMessage.PERM, permission)
        }
        calls.write(AuthService.ROLE_GRANT_PERMISSION, request)
    }

    override suspend fun revokePermission(role: String, key: ByteString, configure: PermissionBuilder.() -> Unit) {
        val end = AuthCalls.rangeEndOf(key, configure)
        val request = message(AuthRoleRevokePermissionRequestMessage) {
            set(AuthRoleRevokePermissionRequestMessage.ROLE, AuthCalls.checked(role))
            set(AuthRoleRevokePermissionRequestMessage.KEY, key)
            set(AuthRoleRevokePermissionRequestMessage.RANGE_END, end)
        }
        calls.write(AuthService.ROLE_REVOKE_PERMISSION, request)
    }
}
