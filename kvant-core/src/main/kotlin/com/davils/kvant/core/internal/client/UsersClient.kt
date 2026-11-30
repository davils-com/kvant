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
import com.davils.krypt.core.SecretText
import com.davils.kvant.core.auth.Users
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.AuthService
import com.davils.kvant.core.protocol.schema.AuthUserAddRequestMessage
import com.davils.kvant.core.protocol.schema.AuthUserChangePasswordRequestMessage
import com.davils.kvant.core.protocol.schema.AuthUserDeleteRequestMessage
import com.davils.kvant.core.protocol.schema.AuthUserGetRequestMessage
import com.davils.kvant.core.protocol.schema.AuthUserGetResponseMessage
import com.davils.kvant.core.protocol.schema.AuthUserGrantRoleRequestMessage
import com.davils.kvant.core.protocol.schema.AuthUserListRequestMessage
import com.davils.kvant.core.protocol.schema.AuthUserListResponseMessage
import com.davils.kvant.core.protocol.schema.AuthUserRevokeRoleRequestMessage
import com.davils.kvant.core.protocol.schema.UserAddOptionsMessage

internal class UsersClient(private val calls: AuthCalls) : Users {
    override suspend fun add(name: String, password: SecretText?) {
        val request = message(AuthUserAddRequestMessage) {
            set(AuthUserAddRequestMessage.NAME, AuthCalls.checked(name))
            password?.reveal { chars -> set(AuthUserAddRequestMessage.PASSWORD, String(chars)) }
            val options = message(UserAddOptionsMessage) { set(UserAddOptionsMessage.NO_PASSWORD, password == null) }
            set(AuthUserAddRequestMessage.OPTIONS, options)
        }
        calls.write(AuthService.USER_ADD, request)
    }

    override suspend fun roles(name: String): List<String> {
        val request = message(
            AuthUserGetRequestMessage,
        ) { set(AuthUserGetRequestMessage.NAME, AuthCalls.checked(name)) }
        return calls.read(AuthService.USER_GET, request).strings(AuthUserGetResponseMessage.ROLES)
    }

    override suspend fun list(): List<String> {
        val response = calls.read(AuthService.USER_LIST, message(AuthUserListRequestMessage))
        return response.strings(AuthUserListResponseMessage.USERS)
    }

    override suspend fun delete(name: String) {
        calls.write(
            AuthService.USER_DELETE,
            message(AuthUserDeleteRequestMessage) { set(AuthUserDeleteRequestMessage.NAME, AuthCalls.checked(name)) },
        )
    }

    override suspend fun changePassword(name: String, password: SecretText) {
        val request = message(AuthUserChangePasswordRequestMessage) {
            set(AuthUserChangePasswordRequestMessage.NAME, AuthCalls.checked(name))
            password.reveal { chars -> set(AuthUserChangePasswordRequestMessage.PASSWORD, String(chars)) }
        }
        calls.write(AuthService.USER_CHANGE_PASSWORD, request)
    }

    override suspend fun grantRole(user: String, role: String) {
        val request = message(AuthUserGrantRoleRequestMessage) {
            set(AuthUserGrantRoleRequestMessage.USER, AuthCalls.checked(user))
            set(AuthUserGrantRoleRequestMessage.ROLE, AuthCalls.checked(role))
        }
        calls.write(AuthService.USER_GRANT_ROLE, request)
    }

    override suspend fun revokeRole(user: String, role: String) {
        val request = message(AuthUserRevokeRoleRequestMessage) {
            set(AuthUserRevokeRoleRequestMessage.NAME, AuthCalls.checked(user))
            set(AuthUserRevokeRoleRequestMessage.ROLE, AuthCalls.checked(role))
        }
        calls.write(AuthService.USER_REVOKE_ROLE, request)
    }
}
