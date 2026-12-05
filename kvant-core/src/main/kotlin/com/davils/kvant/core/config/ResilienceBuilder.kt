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

package com.davils.kvant.core.config

import com.davils.kontinuity.bulkhead.BulkheadConfig
import com.davils.kontinuity.bulkhead.BulkheadConfigBuilder
import com.davils.kontinuity.bulkhead.bulkheadConfig
import com.davils.kontinuity.circuitbreaker.CircuitBreakerConfig
import com.davils.kontinuity.circuitbreaker.CircuitBreakerConfigBuilder
import com.davils.kontinuity.circuitbreaker.circuitBreakerConfig
import com.davils.kontinuity.core.backoff.exponential
import com.davils.kontinuity.core.backoff.fixed
import com.davils.kontinuity.core.backoff.jittered
import com.davils.kontinuity.core.backoff.proportional
import com.davils.kontinuity.retry.RetryConfig
import com.davils.kontinuity.retry.RetryConfigBuilder
import com.davils.kontinuity.retry.retryConfig
import com.davils.kore.core.annotation.DavilsDsl
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val DEFAULT_ATTEMPTS: Int = 5
private val FIRST_DELAY: Duration = 50.milliseconds
private val LONGEST_DELAY: Duration = 2.seconds
private val OPEN_WAIT: Duration = 5.seconds

private val DEFAULT_CIRCUIT_BREAKER: CircuitBreakerConfig = circuitBreakerConfig {
    waitInOpenState = fixed(OPEN_WAIT)
}

/**
 * The builder of a [Resilience], used by `resilience { }` of a client.
 *
 * A builder is not thread-safe and is used only inside its block.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class ResilienceBuilder internal constructor() {
    /**
     * See [Resilience.retry]; [DEFAULT_RETRY] unless it is set.
     *
     * @since 1.0.0
     */
    public var retry: RetryConfig = DEFAULT_RETRY

    /**
     * See [Resilience.circuitBreaker]; unless it is set, the defaults of Kontinuity except that a breaker stays open
     * for 5 seconds instead of a minute. A refusal that every member answers while etcd elects a leader, such as
     * `etcdserver: no leader`, is retried but never counted against the breaker of a member, so an election does not
     * open the breakers of every member at once.
     *
     * @since 1.0.0
     */
    public var circuitBreaker: CircuitBreakerConfig? = DEFAULT_CIRCUIT_BREAKER

    /**
     * See [Resilience.bulkhead]; `null` unless it is set.
     *
     * @since 1.0.0
     */
    public var bulkhead: BulkheadConfig? = null

    /**
     * Configures the retries, starting from [DEFAULT_RETRY], such as `retry { maxAttempts = 3 }`.
     *
     * @param block configures the retries.
     * @throws com.davils.kore.core.validation.report.ValidationException if the retries are not valid.
     * @since 1.0.0
     */
    public fun retry(block: RetryConfigBuilder.() -> Unit) {
        retry = retryConfig(base = retry, configure = block)
    }

    /**
     * Configures the circuit breaker of every member, starting from the defaults of [circuitBreaker].
     *
     * @param block configures the circuit breaker.
     * @throws com.davils.kore.core.validation.report.ValidationException if the circuit breaker is not valid.
     * @since 1.0.0
     */
    public fun circuitBreaker(block: CircuitBreakerConfigBuilder.() -> Unit) {
        circuitBreaker = circuitBreakerConfig(base = DEFAULT_CIRCUIT_BREAKER, configure = block)
    }

    /**
     * Bounds the concurrent calls of the client, such as `bulkhead { maxConcurrentCalls = 256 }`.
     *
     * @param block configures the bulkhead.
     * @throws com.davils.kore.core.validation.report.ValidationException if the bulkhead is not valid.
     * @since 1.0.0
     */
    public fun bulkhead(block: BulkheadConfigBuilder.() -> Unit) {
        bulkhead = bulkheadConfig(configure = block)
    }

    internal fun build(): Resilience = Resilience(retry = retry, circuitBreaker = circuitBreaker, bulkhead = bulkhead)

    /**
     * The defaults of the resilience.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The retries unless others are set: 5 attempts with an exponential backoff from 50 milliseconds to 2
         * seconds, spread by a proportional jitter.
         *
         * @since 1.0.0
         */
        public val DEFAULT_RETRY: RetryConfig = retryConfig {
            maxAttempts = DEFAULT_ATTEMPTS
            val growing = exponential(initial = FIRST_DELAY, maximum = LONGEST_DELAY)
            backoff = growing.jittered(proportional())
        }
    }
}
