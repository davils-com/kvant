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

package com.davils.kvant.core.endpoint

private const val SCHEME_SEPARATOR: String = "://"

/**
 * How kvant talks to an [Endpoint].
 *
 * @property prefix the scheme as it starts a URL, such as `https://`.
 * @property isSecure whether the connection is protected by TLS.
 * @since 1.0.0
 */
public enum class EndpointScheme(public val prefix: String, public val isSecure: Boolean) {
    /**
     * HTTP/2 over TLS, the default and the only scheme kvant accepts without an explicit permission.
     *
     * @since 1.0.0
     */
    HTTPS(prefix = "https$SCHEME_SEPARATOR", isSecure = true),

    /**
     * HTTP/2 in plaintext, accepted only when the configuration allows it explicitly and never with credentials.
     *
     * @since 1.0.0
     */
    HTTP(prefix = "http$SCHEME_SEPARATOR", isSecure = false),
}
