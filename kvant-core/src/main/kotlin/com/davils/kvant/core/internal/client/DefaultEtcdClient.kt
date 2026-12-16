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

@file:OptIn(DavilsInternal::class, ExperimentalAtomicApi::class)

package com.davils.kvant.core.internal.client

import com.davils.kollect.core.health.Health
import com.davils.kollect.core.health.HealthIndicator
import com.davils.kollect.core.health.ReasonCode
import com.davils.kontinuity.bulkhead.bulkhead
import com.davils.kontinuity.circuitbreaker.CircuitBreaker
import com.davils.kontinuity.circuitbreaker.circuitBreaker
import com.davils.kontinuity.core.Environment
import com.davils.kontinuity.core.environment
import com.davils.kontinuity.core.filter.ResultFilter
import com.davils.kontinuity.retry.retry
import com.davils.kontinuity.retry.retryConfig
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.random.SecureEntropy
import com.davils.kvant.core.EtcdClient
import com.davils.kvant.core.auth.Auth
import com.davils.kvant.core.cluster.Cluster
import com.davils.kvant.core.config.ClientConfiguration
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.internal.discovery.Discoverer
import com.davils.kvant.core.internal.discovery.SrvLookup
import com.davils.kvant.core.internal.grpc.Descriptors
import com.davils.kvant.core.internal.isTokenCharacter
import com.davils.kvant.core.internal.isTokenSized
import com.davils.kvant.core.internal.request.KeySpace
import com.davils.kvant.core.internal.transport.EndpointPool
import com.davils.kvant.core.internal.transport.PoolSettings
import com.davils.kvant.core.kv.KeyValueStore
import com.davils.kvant.core.lease.Leases
import com.davils.kvant.core.maintenance.Maintenance
import com.davils.kvant.core.namespace.Namespace
import com.davils.kvant.core.protocol.CodecLimits
import com.davils.kvant.core.protocol.MessageCodec
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.AuthService
import com.davils.kvant.core.protocol.schema.AuthenticateRequestMessage
import com.davils.kvant.core.protocol.schema.AuthenticateResponseMessage
import com.davils.kvant.core.watch.Watcher
import io.grpc.ManagedChannel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.bytestring.ByteString
import java.util.concurrent.TimeUnit
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.fetchAndIncrement
import kotlin.time.Duration
import kotlin.time.TimeSource

private const val RETRY_NAME: String = "kvant.calls"
private const val BULKHEAD_NAME: String = "kvant.calls"
private const val BREAKER_PREFIX: String = "kvant.member-"
private const val PHASE_WATCHES: String = "watches"
private const val PHASE_BACKGROUND: String = "background"
private const val PHASE_CHANNELS: String = "channels"

internal class DefaultEtcdClient(
    override val configuration: ClientConfiguration,
    parent: CoroutineScope,
    channels: ChannelSource,
    private val blocking: CoroutineDispatcher,
) : EtcdClient {
    private val closed: AtomicBoolean = AtomicBoolean(false)
    private val members: AtomicInt = AtomicInt(0)
    private val job: Job = SupervisorJob(parent.coroutineContext[Job])
    private val scope: CoroutineScope = CoroutineScope(parent.coroutineContext + job)
    private val reporter: Reporter = Reporter(
        client = configuration.name,
        telemetry = configuration.telemetry,
        logger = configuration.logger,
        failures = configuration.failures,
    )
    private val environment: Environment = resilienceEnvironment()
    private val requests: MessageCodec = MessageCodec(
        CodecLimits(maxMessageBytes = configuration.limits.maxRequestBytes),
    )
    private val responses: MessageCodec = MessageCodec(
        CodecLimits(
            maxMessageBytes = configuration.limits.maxResponseBytes,
            maxFields = configuration.limits.maxResponseValues,
        ),
    )
    private val descriptors: Descriptors = Descriptors(responses)
    private val transport: ChannelSource = channels
    private val gate: Gate = Gate(
        policy = configuration.version,
        descriptors = descriptors,
        requests = requests,
        reporter = reporter,
        timeout = configuration.timeouts.connect,
        tokens = ::currentTokens,
    )
    private val pool: EndpointPool = EndpointPool(
        PoolSettings(
            opener = transport::open,
            breaker = ::breakerOf,
            gate = gate::verdictOf,
            selection = configuration.selection,
            entropy = SecureEntropy,
            gateTimeout = configuration.timeouts.attempt,
            breakerChanged = reporter.log::breakerChanged,
        ),
    )
    private val invoker: Invoker = Invoker(invokerParts())
    private val keeper: LeaseKeeper = LeaseKeeper(invoker, scope, reporter)
    private val hub: WatchHub = WatchHub(
        invoker = invoker,
        scope = scope,
        limits = configuration.limits,
        reporter = reporter,
    )
    private val services: Services = Services(
        configuration = configuration,
        invoker = invoker,
        hub = hub,
        keeper = keeper,
        maxTransactionOperations = configuration.limits.maxTransactionOperations,
        isClosed = { closed.load() },
    )
    private val root: NamespaceView = NamespaceView(KeySpace(configuration.namespace), services)
    private val clusterClient: ClusterClient = ClusterClient(invoker)
    private val discoverer: Discoverer = Discoverer(
        discovery = configuration.discovery,
        pool = pool,
        cluster = clusterClient,
        reporter = reporter,
        lookup = SrvLookup.jndi(blocking),
    )

    override val prefix: ByteString get() = root.prefix
    override val kv: KeyValueStore get() = root.kv
    override val watcher: Watcher get() = root.watcher
    override val leases: Leases get() = root.leases
    override val cluster: Cluster = clusterClient
    override val maintenance: Maintenance = MaintenanceClient(invoker, configuration.limits.maxSnapshotBytes)
    override val auth: Auth = AuthClient(invoker)
    override val endpoints: List<Endpoint> get() = pool.endpoints
    override val isClosed: Boolean get() = closed.load()

    init {
        invoker.tokens = TokenProvider.of(configuration.authentication, ::authenticated, reporter)
        discoverer.start(scope)
    }

    override fun namespaced(prefix: ByteString): Namespace = root.namespaced(prefix)

    override fun healthIndicator(): HealthIndicator = HealthIndicator { health() }

    override suspend fun shutdown() {
        if (!closed.compareAndSet(expectedValue = false, newValue = true)) return
        reporter.log.shutdown(PHASE_WATCHES)
        hub.failAll(EtcdException(EtcdFailure.Closed))
        keeper.closeAll(EtcdException(EtcdFailure.Closed))
        val grace = configuration.timeouts.close
        reporter.log.shutdown(PHASE_BACKGROUND)
        withTimeoutOrNull(grace) { job.cancelAndJoin() }
        reporter.log.shutdown(PHASE_CHANNELS)
        val channels = pool.close()
        channels.forEach(ManagedChannel::shutdown)
        val deadline = TimeSource.Monotonic.markNow() + grace
        withContext(blocking) {
            channels.forEach { channel ->
                val remaining = (-deadline.elapsedNow()).coerceAtLeast(Duration.ZERO)
                channel.awaitTermination(remaining.inWholeMilliseconds, TimeUnit.MILLISECONDS)
            }
        }
        channels.forEach(ManagedChannel::shutdownNow)
        transport.close(grace)
        reporter.log.closed()
    }

    override fun close() {
        if (!closed.compareAndSet(expectedValue = false, newValue = true)) return
        hub.closeAll(EtcdException(EtcdFailure.Closed))
        keeper.closeAll(EtcdException(EtcdFailure.Closed))
        job.cancel()
        pool.close().forEach(ManagedChannel::shutdownNow)
        transport.close(Duration.ZERO)
        reporter.log.closed()
    }

    override fun toString(): String = "EtcdClient(configuration=$configuration, isClosed=$isClosed)"

    private fun currentTokens(): TokenProvider = invoker.tokens

    private suspend fun authenticated(user: String, password: String): String {
        val request = message(AuthenticateRequestMessage) {
            set(AuthenticateRequestMessage.NAME, user)
            set(AuthenticateRequestMessage.PASSWORD, password)
        }
        val call = UnaryCall(
            rpc = AuthService.AUTHENTICATE,
            request = request,
            isWrite = false,
            isAuthenticated = false,
            isGated = false,
        )
        val token = invoker.unary(call).string(AuthenticateResponseMessage.TOKEN)
        val isValid = isTokenSized(token.length) && token.all(::isTokenCharacter)
        if (!isValid) throw EtcdException(EtcdFailure.Malformed)
        return token
    }

    private suspend fun health(): Health {
        val status = try {
            maintenance.status()
        } catch (_: EtcdException) {
            null
        }
        if (status?.hasLeader != true) return Health.down(ReasonCode.Reported)
        return Health.Up.takeIf { status.errors.isEmpty() } ?: Health.degraded(ReasonCode.Reported)
    }

    private fun breakerOf(): CircuitBreaker? {
        val config = configuration.resilience.circuitBreaker ?: return null
        return circuitBreaker(BREAKER_PREFIX + members.fetchAndIncrement(), config, environment)
    }

    private fun invokerParts(): InvokerParts {
        val resilience = configuration.resilience
        val retryConfig = retryConfig(base = resilience.retry) {
            failures {
                isCauseChainSearched = false
                record(RetryableAttempt::class)
            }
            results = ResultFilter.None
            isFailingAfterMaxAttempts = false
            onDiscardedResult = null
        }
        return InvokerParts(
            pool = pool,
            descriptors = descriptors,
            requests = requests,
            retry = retry(RETRY_NAME, retryConfig, environment),
            bulkhead = resilience.bulkhead?.let { config -> bulkhead(BULKHEAD_NAME, config, environment) },
            reporter = reporter,
            timeouts = configuration.timeouts,
            isLeaderRequired = configuration.isLeaderRequired,
            isClosed = { closed.load() },
        )
    }

    private fun resilienceEnvironment(): Environment = environment {
        val telemetry = configuration.telemetry
        tracer = telemetry.tracer
        telemetry.events?.let(::events)
        telemetry.meters?.let(::meters)
    }
}
