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

import com.davils.konnect.core.port.Port
import com.davils.kvant.core.endpoint.internal.parseEndpoint

/**
 * The address of one member of etcd that serves clients, such as `https://etcd-0.example.com:2379`.
 *
 * An endpoint is parsed strictly by [parse]: only the schemes of [EndpointScheme], a host name after RFC 1123 or an
 * IP address, and an optional port are accepted; user information, a path, a query and a fragment are refused. The
 * host is kept in lower case and an IPv6 address without brackets. An endpoint is immutable and safe to share
 * between threads.
 *
 * @property scheme how kvant talks to the member.
 * @property host the host name or the IP address of the member.
 * @property port the client port of the member, [DEFAULT_PORT] unless the URL names another one.
 * @since 1.0.0
 */
public class Endpoint internal constructor(
    public val scheme: EndpointScheme,
    public val host: String,
    public val port: Port,
) {
    /**
     * Whether the endpoint names an IPv6 address, which its [authority] writes in brackets.
     *
     * @since 1.0.0
     */
    public val isIpv6: Boolean get() = host.contains(':')

    /**
     * The host and the port as an HTTP authority, such as `etcd-0:2379` or `[::1]:2379`.
     *
     * @since 1.0.0
     */
    public val authority: String get() = "${hostText()}:${port.value}"

    /**
     * Whether the connection to this endpoint is protected by TLS.
     *
     * @since 1.0.0
     */
    public val isSecure: Boolean get() = scheme.isSecure

    /**
     * Compares the scheme, the host and the port.
     *
     * @param other the object to compare with.
     * @return `true` if [other] is the same endpoint.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean =
        other is Endpoint && other.scheme == scheme && other.host == host && other.port == port

    /**
     * Combines the scheme, the host and the port.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int = (scheme.hashCode() * PRIME + host.hashCode()) * PRIME + port.hashCode()

    /**
     * Shows the endpoint as its canonical URL, such as `https://etcd-0:2379`.
     *
     * @return the URL.
     * @since 1.0.0
     */
    override fun toString(): String = "${scheme.prefix}$authority"

    private fun hostText(): String {
        if (!isIpv6) return host
        return "[$host]"
    }

    /**
     * Parsing and the defaults of endpoints.
     *
     * @since 1.0.0
     */
    public companion object {
        private const val PRIME: Int = 31

        /**
         * The client port of etcd unless a URL names another one: 2379.
         *
         * @since 1.0.0
         */
        public val DEFAULT_PORT: Port = Port(2379)

        /**
         * Parses an endpoint URL, such as `https://10.0.0.1:2379` or `https://[fd00::1]`.
         *
         * @param text the URL, at most [com.davils.kvant.core.Limits.MAX_ENDPOINT_LENGTH] characters.
         * @return the endpoint.
         * @throws IllegalArgumentException if the text is not a valid endpoint; the message never quotes the text.
         * @since 1.0.0
         */
        public fun parse(text: String): Endpoint =
            requireNotNull(parseOrNull(text)) { "The text is not a valid endpoint of etcd" }

        /**
         * Parses an endpoint URL like [parse], but returns `null` instead of throwing.
         *
         * @param text the URL.
         * @return the endpoint, or `null` if the text is not a valid endpoint.
         * @since 1.0.0
         */
        public fun parseOrNull(text: String): Endpoint? = parseEndpoint(text)

        /**
         * Creates an endpoint from its parts.
         *
         * @param scheme how kvant talks to the member.
         * @param host a host name after RFC 1123 or an IP address, in any case.
         * @param port the client port, from 1 to 65535.
         * @return the endpoint.
         * @throws IllegalArgumentException if the host or the port is not valid.
         * @since 1.0.0
         */
        public fun of(scheme: EndpointScheme, host: String, port: Port = DEFAULT_PORT): Endpoint {
            val parsed = parseOrNull("${scheme.prefix}${bracketed(host)}:${port.value}")
            return requireNotNull(parsed) { "The host or the port is not valid for an endpoint of etcd" }
        }

        private fun bracketed(host: String): String {
            if (!host.contains(':')) return host
            return "[$host]"
        }
    }
}
