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
import com.davils.kvant.core.telemetry.ClientEvent
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class PasswordToken(
    private val credential: Authentication.Password,
    private val exchange: TokenExchange,
    private val reporter: Reporter,
) : TokenProvider {
    override val isRenewable: Boolean = true

    private val lock: Mutex = Mutex()

    @Volatile
    private var token: String? = null

    override suspend fun current(): String = token ?: lock.withLock { token ?: fresh() }

    override fun invalidate(token: String) {
        if (this.token == token) this.token = null
    }

    private suspend fun fresh(): String {
        val password = credential.password.reveal(::String)
        val issued = exchange.authenticate(credential.user, password)
        token = issued
        reporter.publish { ClientEvent.TokenRefreshed(reporter.client) }
        return issued
    }
}
