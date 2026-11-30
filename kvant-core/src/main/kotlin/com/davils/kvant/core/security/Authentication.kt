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

package com.davils.kvant.core.security

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.krypt.core.SecretText
import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.Limits
import com.davils.kvant.core.internal.checkName
import com.davils.kvant.core.internal.isTokenCharacter
import com.davils.kvant.core.internal.isTokenSized

/**
 * How a client proves who it is to etcd.
 *
 * A credential is only ever sent over TLS; a configuration that would send one over plaintext is refused. No
 * `toString` shows a password or a token, and a user name only escaped.
 *
 * @since 1.0.0
 */
public sealed interface Authentication : Validatable {
    /**
     * Checks the parts of the credential; only [Password] has something to check.
     *
     * @receiver the validation that collects the violations.
     * @since 1.0.0
     */
    override fun ValidationScope.validate(): Unit = Unit

    /**
     * No credential; etcd treats the client as a guest, or as the user named by the common name of its client
     * certificate when etcd runs with `--client-cert-auth`.
     *
     * @since 1.0.0
     */
    public data object None : Authentication

    /**
     * A user name and a password, which the client trades for a token by `Authenticate` and trades again whenever
     * etcd reports the token as invalid or outdated.
     *
     * The client never copies the password into a string; it reveals it only while it writes the request.
     *
     * @property user the name of the user, 1 to [Limits.MAX_NAME_LENGTH] characters that can be shown safely.
     * @property password the password; the client does not destroy it, its owner does after closing the client.
     * @since 1.0.0
     */
    public class Password(public val user: String, public val password: SecretText) : Authentication {
        /**
         * Reports a user name that is empty, too long or not safe to show with the code
         * [ClientViolationCodes.INVALID_NAME].
         *
         * @receiver the validation that collects the violations.
         * @since 1.0.0
         */
        override fun ValidationScope.validate() {
            checkName(::user, user, Limits.MAX_NAME_LENGTH)
        }

        /**
         * Shows the escaped user name, never the password.
         *
         * @return the credential as text.
         * @since 1.0.0
         */
        override fun toString(): String = "Password(user=${SafeText.text(user)}, password=${SafeText.REDACTED})"
    }

    /**
     * A token that etcd issued, such as a JWT, sent as it is; it is never refreshed, so a call fails once it expires.
     *
     * @property token the token, at most [Limits.MAX_TOKEN_LENGTH] characters.
     * @since 1.0.0
     */
    public class Token(public val token: SecretText) : Authentication {
        /**
         * Reports a token that is empty or longer than [Limits.MAX_TOKEN_LENGTH] with the code
         * [ClientViolationCodes.INVALID_NAME].
         *
         * @receiver the validation that collects the violations.
         * @since 1.0.0
         */
        override fun ValidationScope.validate() {
            val isValid = token.reveal { characters ->
                isTokenSized(
                    characters.size,
                ) &&
                    characters.all(::isTokenCharacter)
            }
            if (isValid) return
            fail(::token, "must hold 1 to ${Limits.MAX_TOKEN_LENGTH} characters", ClientViolationCodes.INVALID_NAME)
        }

        /**
         * Shows that a token is set, never the token.
         *
         * @return the credential as text.
         * @since 1.0.0
         */
        override fun toString(): String = "Token(token=${SafeText.REDACTED})"
    }

    /**
     * The common name of the client certificate names the user, as etcd does with `--client-cert-auth`; the client
     * sends no token, and the configuration must give TLS a client identity.
     *
     * @since 1.0.0
     */
    public data object Certificate : Authentication
}
