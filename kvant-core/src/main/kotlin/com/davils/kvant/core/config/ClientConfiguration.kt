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
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kore.core.validation.violation.ViolationCode
import com.davils.kore.kheck.Logger
import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.Limits
import com.davils.kvant.core.endpoint.Discovery
import com.davils.kvant.core.endpoint.EndpointSelection
import com.davils.kvant.core.internal.checkLimit
import com.davils.kvant.core.internal.checkName
import com.davils.kvant.core.protocol.ChannelOpener
import com.davils.kvant.core.security.Authentication
import com.davils.kvant.core.security.TransportSecurity
import com.davils.kvant.core.telemetry.Telemetry
import kotlinx.io.bytestring.ByteString
import java.util.concurrent.ThreadFactory

private const val H2: String = "h2"
private const val NONE: String = "none"

/**
 * The configuration of an [com.davils.kvant.core.EtcdClient], built by [com.davils.kvant.core.etcdClient].
 *
 * A configuration is immutable and safe to share between threads.
 *
 * @since 1.0.0
 */
public class ClientConfiguration internal constructor(builder: ClientConfigurationBuilder) : Validatable {
    private val declaredDiscovery: Discovery? = builder.discovery

    /**
     * The name of the client in its telemetry, 1 to [Limits.MAX_CLIENT_NAME_LENGTH] characters.
     *
     * @since 1.0.0
     */
    public val name: String = builder.name

    /**
     * Where the client finds the members.
     *
     * @throws IllegalStateException if the configuration was not validated, which only a configuration that never
     *   left its builder can be.
     * @since 1.0.0
     */
    public val discovery: Discovery get() = checkNotNull(declaredDiscovery) { "The configuration was not validated" }

    /**
     * How the client picks the member of a call.
     *
     * @since 1.0.0
     */
    public val selection: EndpointSelection = builder.selection

    /**
     * The TLS of the connections, or `null` for TLS with the trust store of the system.
     *
     * @since 1.0.0
     */
    public val tls: TransportSecurity.Tls? = builder.tls

    /**
     * Whether plaintext endpoints are allowed.
     *
     * @since 1.0.0
     */
    public val isInsecureTransportAllowed: Boolean = builder.isInsecureTransportAllowed

    /**
     * How the client proves who it is.
     *
     * @since 1.0.0
     */
    public val authentication: Authentication = builder.authentication

    /**
     * The prefix every key of the client gets, so the client sees only its own part of the store; empty for none.
     *
     * @since 1.0.0
     */
    public val namespace: ByteString = builder.namespace

    /**
     * Whether a member without a leader refuses a call at once instead of holding it, as `WithRequireLeader` of the
     * client of etcd does.
     *
     * @since 1.0.0
     */
    public val isLeaderRequired: Boolean = builder.isLeaderRequired

    /**
     * The times the client waits.
     *
     * @since 1.0.0
     */
    public val timeouts: Timeouts = builder.timeouts

    /**
     * The limits the client keeps.
     *
     * @since 1.0.0
     */
    public val limits: LimitSettings = builder.limits

    /**
     * How the client copes with failing members.
     *
     * @since 1.0.0
     */
    public val resilience: Resilience = builder.resilience

    /**
     * Where the client reports what it does.
     *
     * @since 1.0.0
     */
    public val telemetry: Telemetry = builder.telemetry

    /**
     * The logger the client and the coordination built on it write to, [Logger.None] unless it is set.
     *
     * The client writes below the child `kvant.core.client` of the logger: a connection to a member, a member it
     * refused, a change of the endpoints and of the leader, a breaker of a member that opens or closes, a call that
     * failed after its retries, a watch stream that is opened again, a watch whose revision was compacted, a lost
     * lease, an unexpected failure of a background loop and the steps of a shutdown. The coordination of
     * kvant-concurrency writes below `kvant.concurrency`, the mirrors of kvant-sync below `kvant.sync`. A record never
     * carries a key, a value, a user name, a password or a token: it names the client, endpoints, member ids,
     * revisions, lease ids, methods, error names and counts.
     *
     * A logger must not block; a disabled level costs one check of the level and allocates nothing.
     *
     * @since 2.0.0
     */
    public val logger: Logger = builder.logger

    /**
     * The failure handler of Knot that the unexpected failures of the background loops of the client go to, or `null`
     * to only log them.
     *
     * A watch stream, the keepalive of leases, the discovery of members and the keepalive of a session of
     * kvant-concurrency run in the background, where no caller sees a failure. A failure there that is not an
     * [com.davils.kvant.core.failure.EtcdException], such as a defect, is submitted to this handler with an origin
     * of the kind `etcd-watch`, `etcd-lease-keepalive`, `etcd-discovery` or `etcd-session` and the name of the client
     * as its subject, logged as an error and handed to the watches and leases the loop served, which fail with it.
     * A loop never submits a failure of etcd that it retries; [com.davils.kvant.core.failure.etcdFailures] lets a
     * handler ignore the transient ones of the callers of the client as well.
     *
     * The client never closes the handler; its owner does, after the client.
     *
     * @since 2.0.0
     */
    public val failures: FailureHandler? = builder.failures

    /**
     * Which versions of etcd the client works with.
     *
     * @since 1.0.0
     */
    public val version: VersionPolicy = builder.version

    /**
     * How many threads the event loop of the client runs, from 1 to [Limits.MAX_IO_THREADS]; the threads belong to
     * the client and end when it closes.
     *
     * @since 1.0.0
     */
    public val ioThreads: Int = builder.ioThreads

    /**
     * Creates the threads of the event loop, or `null` for daemon threads named after the client.
     *
     * @since 1.0.0
     */
    public val threadFactory: ThreadFactory? = builder.threadFactory

    internal val channelOpener: ChannelOpener? = builder.channelOpener

    /**
     * Reports a missing discovery with [ViolationCode.REQUIRED]; plaintext endpoints without
     * [isInsecureTransportAllowed] with [ClientViolationCodes.INSECURE_TRANSPORT]; a credential over plaintext with
     * [ClientViolationCodes.CREDENTIAL_OVER_PLAINTEXT]; a TLS context without `h2`, or a certificate authentication
     * without a client identity, with [ClientViolationCodes.INVALID_TLS]; an invalid name with
     * [ClientViolationCodes.INVALID_NAME]; and the violations of the parts.
     *
     * @receiver the validation that collects the violations.
     * @since 1.0.0
     */
    override fun ValidationScope.validate() {
        checkName(::name, name, Limits.MAX_CLIENT_NAME_LENGTH)
        checkLimit(::ioThreads, ioThreads.toLong(), 1L..Limits.MAX_IO_THREADS.toLong())
        within(::authentication) { with(authentication) { validate() } }
        val found = declaredDiscovery ?: return fail(::discovery, "is required", ViolationCode.REQUIRED)
        checkTransport(found)
        checkTls()
    }

    /**
     * Shows the configuration; the credential only by its kind and never a secret.
     *
     * @return the configuration as text.
     * @since 1.0.0
     */
    override fun toString(): String {
        val shownName = SafeText.text(name)
        val shownDiscovery = declaredDiscovery ?: NONE
        val shownTls = tls ?: NONE
        return "ClientConfiguration(name=$shownName, discovery=$shownDiscovery, selection=$selection, " +
            "tls=$shownTls, authentication=$authentication, namespace=<${namespace.size} bytes>, " +
            "isLeaderRequired=$isLeaderRequired, timeouts=$timeouts, limits=$limits, resilience=$resilience, " +
            "telemetry=$telemetry, logger=${logger.name}, failures=${failures != null}, version=$version, " +
            "ioThreads=$ioThreads)"
    }

    private fun ValidationScope.checkTransport(found: Discovery) {
        val isPlaintext = found.endpoints.any { endpoint -> !endpoint.isSecure } || found.dnsSrv?.isSecure == false
        if (!isPlaintext) return
        if (!isInsecureTransportAllowed) fail(::discovery, "uses plaintext", ClientViolationCodes.INSECURE_TRANSPORT)
        if (tls != null) fail(::tls, "is set for plaintext endpoints", ClientViolationCodes.INSECURE_TRANSPORT)
        if (authentication == Authentication.None) return
        fail(::authentication, "would be sent in plaintext", ClientViolationCodes.CREDENTIAL_OVER_PLAINTEXT)
    }

    private fun ValidationScope.checkTls() {
        val configured = tls?.run { context.configuration }
        val isH2Offered = configured?.run { H2 in applicationProtocols } != false
        if (!isH2Offered) fail(::tls, "must offer the application protocol h2", ClientViolationCodes.INVALID_TLS)
        val isIdentityNeeded = authentication == Authentication.Certificate
        val hasIdentity = configured?.run { identities.isNotEmpty() } == true
        if (isIdentityNeeded && !hasIdentity) fail(::tls, "needs a client identity", ClientViolationCodes.INVALID_TLS)
        val isHostUnchecked = configured?.isHostnameVerified == false
        val hasSecret = authentication is Authentication.Password || authentication is Authentication.Token
        if (isHostUnchecked && hasSecret) {
            fail(::tls, "must verify host names when a credential is sent", ClientViolationCodes.INVALID_TLS)
        }
    }
}
