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
import com.davils.kvant.core.auth.Auth
import com.davils.kvant.core.auth.AuthStatus
import com.davils.kvant.core.auth.Roles
import com.davils.kvant.core.auth.Users
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.AuthDisableRequestMessage
import com.davils.kvant.core.protocol.schema.AuthEnableRequestMessage
import com.davils.kvant.core.protocol.schema.AuthService
import com.davils.kvant.core.protocol.schema.AuthStatusRequestMessage
import com.davils.kvant.core.protocol.schema.AuthStatusResponseMessage

internal class AuthClient(invoker: Invoker) : Auth {
    private val calls: AuthCalls = AuthCalls(invoker)

    override val users: Users = UsersClient(calls)

    override val roles: Roles = RolesClient(calls)

    override suspend fun enable() {
        calls.write(AuthService.AUTH_ENABLE, message(AuthEnableRequestMessage))
    }

    override suspend fun disable() {
        calls.write(AuthService.AUTH_DISABLE, message(AuthDisableRequestMessage))
    }

    override suspend fun status(): AuthStatus {
        val response = calls.read(AuthService.AUTH_STATUS, message(AuthStatusRequestMessage))
        return AuthStatus(
            isEnabled = response.bool(AuthStatusResponseMessage.ENABLED),
            revision = response.long(AuthStatusResponseMessage.AUTH_REVISION),
        )
    }
}
