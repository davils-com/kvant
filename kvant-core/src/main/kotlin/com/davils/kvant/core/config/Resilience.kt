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
import com.davils.kontinuity.circuitbreaker.CircuitBreakerConfig
import com.davils.kontinuity.retry.RetryConfig

private const val NONE: String = "none"

/**
 * How a client copes with failing members, through Kontinuity.
 *
 * The [retry] decides how often and how fast a call is tried again, but never whether: the client alone decides which
 * failures allow another attempt, and it never sends a write again that may have reached etcd. Every member has a
 * circuit breaker of its own, so a failing member is skipped until it recovers. Resilience is immutable and safe to
 * share between threads.
 *
 * @property retry the attempts, the backoff and the budget of the retries; its filters of failures and results are
 *   replaced by the client.
 * @property circuitBreaker the circuit breaker of every member, or `null` for none.
 * @property bulkhead the bound of the concurrent calls of the client, or `null` for none.
 * @since 1.0.0
 */
public class Resilience internal constructor(
    public val retry: RetryConfig,
    public val circuitBreaker: CircuitBreakerConfig?,
    public val bulkhead: BulkheadConfig?,
) {
    /**
     * Shows the parts of the resilience.
     *
     * @return the resilience as text.
     * @since 1.0.0
     */
    override fun toString(): String =
        "Resilience(retry=$retry, circuitBreaker=${circuitBreaker ?: NONE}, bulkhead=${bulkhead ?: NONE})"
}
