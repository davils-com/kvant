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

package com.davils.kvant.core.security

import com.davils.krypt.tls.TlsContext

/**
 * How a client protects its connections.
 *
 * @since 1.0.0
 */
public sealed interface TransportSecurity {
    /**
     * TLS through the context of krypt, with its versions, cipher suites, groups, trust, revocation and hostname
     * verification; the context must offer the application protocol `h2`.
     *
     * The client never changes the context; rotating its identities or its trust takes effect on the next
     * connection, so a [com.davils.krypt.tls.reload.MaterialReloader] can keep it current.
     *
     * @property context the TLS context of a client.
     * @since 1.0.0
     */
    public class Tls(public val context: TlsContext) : TransportSecurity {
        /**
         * Shows the role and the versions of the context.
         *
         * @return the security as text.
         * @since 1.0.0
         */
        override fun toString(): String = "Tls(versions=${context.configuration.versions})"
    }

    /**
     * No protection at all: every byte, keys and values included, travels in plaintext. Allowed only when the
     * configuration says so explicitly, and never together with a credential.
     *
     * @since 1.0.0
     */
    public data object Plaintext : TransportSecurity
}
