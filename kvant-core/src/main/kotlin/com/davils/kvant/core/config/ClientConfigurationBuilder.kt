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

package com.davils.kvant.core.config

import com.davils.knot.failure.FailureHandler
import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.dsl.ValidatingBuilder
import com.davils.kore.kheck.Logger
import com.davils.krypt.core.SecretText
import com.davils.krypt.primitive.Crypto
import com.davils.krypt.tls.TlsConfigurationBuilder
import com.davils.krypt.tls.TlsContext
import com.davils.krypt.tls.TlsRole
import com.davils.krypt.tls.tls
import com.davils.kvant.core.endpoint.Discovery
import com.davils.kvant.core.endpoint.DiscoveryBuilder
import com.davils.kvant.core.endpoint.EndpointSelection
import com.davils.kvant.core.protocol.ChannelOpener
import com.davils.kvant.core.security.Authentication
import com.davils.kvant.core.security.TransportSecurity
import com.davils.kvant.core.telemetry.Telemetry
import com.davils.kvant.core.telemetry.TelemetryBuilder
import kotlinx.io.bytestring.ByteString
import kotlinx.io.bytestring.encodeToByteString
import java.util.concurrent.ThreadFactory

private val H2: List<String> = listOf("h2")

/**
 * The builder behind [com.davils.kvant.core.etcdClient], which collects the configuration of a client.
 *
 * Such as:
 * ```
 * etcdClient(scope) {
 *     name = "billing"
 *     endpoints("https://etcd-0:2379", "https://etcd-1:2379", "https://etcd-2:2379")
 *     tls(crypto) { identities = listOf(identity); trust { anchors = anchors } }
 *     password("billing", secret)
 * }
 * ```
 *
 * A builder is not thread-safe; it is configured and evaluated by one thread, for one client. Once it was evaluated,
 * every change throws an [IllegalStateException].
 *
 * @since 1.0.0
 */
@DavilsDsl
public class ClientConfigurationBuilder internal constructor() : ValidatingBuilder<ClientConfiguration>() {
    internal var discovery: Discovery? = null
    internal var tls: TransportSecurity.Tls? = null
    internal var isInsecureTransportAllowed: Boolean = false
    internal var timeouts: Timeouts = TimeoutsBuilder().build()
    internal var limits: LimitSettings = LimitSettingsBuilder().build()
    internal var version: VersionPolicy = VersionPolicyBuilder().build()
    internal var resilience: Resilience = ResilienceBuilder().build()
    internal var telemetry: Telemetry = Telemetry.None

    override val subject: String get() = "etcd client"

    /**
     * See [ClientConfiguration.name]; [DEFAULT_NAME] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var name: String = DEFAULT_NAME
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [ClientConfiguration.selection]; [EndpointSelection.ROUND_ROBIN] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var selection: EndpointSelection = EndpointSelection.ROUND_ROBIN
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [ClientConfiguration.authentication]; [Authentication.None] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var authentication: Authentication = Authentication.None
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [ClientConfiguration.namespace]; empty unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var namespace: ByteString = ByteString()
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [ClientConfiguration.isLeaderRequired]; `true` unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var isLeaderRequired: Boolean = true
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [ClientConfiguration.ioThreads]; [DEFAULT_IO_THREADS] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var ioThreads: Int = DEFAULT_IO_THREADS
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [ClientConfiguration.threadFactory]; `null` unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var threadFactory: ThreadFactory? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * Opens the channels in place of the transport of kvant; only `kvant-testing` sets it.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    @DavilsInternal
    public var channelOpener: ChannelOpener? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [ClientConfiguration.logger]; [Logger.None] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 2.0.0
     */
    public var logger: Logger = Logger.None
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [ClientConfiguration.failures]; `null` unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 2.0.0
     */
    public var failures: FailureHandler? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * Sets where the client finds the members, such as `discovery { dnsSrv("example.com") }`.
     *
     * @param block configures the discovery.
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public fun discovery(block: DiscoveryBuilder.() -> Unit) {
        discovery = nested(DiscoveryBuilder(), ::discovery, block) ?: return
    }

    /**
     * Sets fixed endpoints by their URLs; a short form of `discovery { static(...) }`.
     *
     * @param urls the URLs of the members.
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public fun endpoints(vararg urls: String) {
        discovery { static(*urls) }
    }

    /**
     * Protects the connections with a TLS context of krypt; the context must offer the application protocol `h2`.
     *
     * @param context the TLS context of a client.
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public fun tls(context: TlsContext) {
        checkOpen()
        tls = TransportSecurity.Tls(context)
    }

    /**
     * Protects the connections with TLS configured by krypt, such as `tls(crypto) { trust { anchors = ca } }`; the
     * client role and the application protocol `h2` are set for the block.
     *
     * @param crypto the cryptography of krypt.
     * @param configure configures the TLS.
     * @throws IllegalStateException if this builder was evaluated already.
     * @throws com.davils.kore.core.validation.report.ValidationException if the TLS is not valid.
     * @since 1.0.0
     */
    public fun tls(crypto: Crypto, configure: TlsConfigurationBuilder.() -> Unit) {
        val configuration = tls(TlsRole.Client, crypto) {
            applicationProtocols = H2
            configure()
        }
        tls(TlsContext(configuration))
    }

    /**
     * Allows plaintext endpoints. Every byte, keys, values and tokens included, then travels without protection, so a
     * credential is refused together with it.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public fun insecureTransport() {
        checkOpen()
        isInsecureTransportAllowed = true
    }

    /**
     * Authenticates with a user name and a password.
     *
     * @param user the name of the user.
     * @param password the password; its owner destroys it after closing the client.
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public fun password(user: String, password: SecretText) {
        authentication = Authentication.Password(user, password)
    }

    /**
     * Authenticates with a token etcd issued, which is never refreshed.
     *
     * @param token the token.
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public fun token(token: SecretText) {
        authentication = Authentication.Token(token)
    }

    /**
     * Authenticates by the common name of the client certificate of [tls].
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public fun certificate() {
        authentication = Authentication.Certificate
    }

    /**
     * Sets the namespace from text, encoded as UTF-8, such as `namespace("/apps/billing/")`.
     *
     * @param prefix the prefix of every key.
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public fun namespace(prefix: String) {
        namespace = prefix.encodeToByteString()
    }

    /**
     * Sets the timeouts.
     *
     * @param block configures the timeouts.
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public fun timeouts(block: TimeoutsBuilder.() -> Unit) {
        timeouts = nested(TimeoutsBuilder(), ::timeouts, block) ?: return
    }

    /**
     * Sets the limits.
     *
     * @param block configures the limits.
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public fun limits(block: LimitSettingsBuilder.() -> Unit) {
        limits = nested(LimitSettingsBuilder(), ::limits, block) ?: return
    }

    /**
     * Sets the version policy.
     *
     * @param block configures the policy.
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public fun version(block: VersionPolicyBuilder.() -> Unit) {
        version = nested(VersionPolicyBuilder(), ::version, block) ?: return
    }

    /**
     * Sets the resilience.
     *
     * @param block configures the resilience.
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public fun resilience(block: ResilienceBuilder.() -> Unit) {
        checkOpen()
        val builder = ResilienceBuilder()
        builder.block()
        resilience = builder.build()
    }

    /**
     * Sets the telemetry, such as `telemetry { meters(registry); events(bus) }`.
     *
     * @param block configures the telemetry.
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public fun telemetry(block: TelemetryBuilder.() -> Unit) {
        checkOpen()
        val builder = TelemetryBuilder()
        builder.block()
        telemetry = builder.build()
    }

    override fun assemble(): ClientConfiguration = ClientConfiguration(this)

    /**
     * The defaults of a client.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The name of a client unless another is set: `etcd`.
         *
         * @since 1.0.0
         */
        public const val DEFAULT_NAME: String = "etcd"

        /**
         * The threads of the event loop unless another number is set: 2.
         *
         * @since 1.0.0
         */
        public const val DEFAULT_IO_THREADS: Int = 2
    }
}
