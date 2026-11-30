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

package com.davils.kvant.core.internal.client

import com.davils.kvant.core.security.Authentication

internal interface TokenProvider {
    val isRenewable: Boolean

    suspend fun current(): String?

    fun invalidate(token: String)

    companion object {
        fun of(authentication: Authentication, exchange: TokenExchange, reporter: Reporter): TokenProvider =
            when (authentication) {
                Authentication.None, Authentication.Certificate -> NoToken
                is Authentication.Token -> StaticToken(authentication.token)
                is Authentication.Password -> PasswordToken(authentication, exchange, reporter)
            }
    }
}
