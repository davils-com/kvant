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

package com.davils.kvant.concurrency

import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kvant.core.ClientViolationCodes
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * The validated settings of a [Session].
 *
 * @since 1.0.0
 */
public class SessionSettings internal constructor(builder: SessionBuilder) : Validatable {
    /**
     * The time to live of the lease.
     *
     * @since 1.0.0
     */
    public val ttl: Duration = builder.ttl

    /**
     * The lease to take over, or `0` to grant one.
     *
     * @since 1.0.0
     */
    public val lease: Long = builder.lease

    /**
     * How long closing waits for the revocation.
     *
     * @since 1.0.0
     */
    public val closeTimeout: Duration = builder.closeTimeout

    /**
     * Reports a time to live or a close timeout out of bounds with the code [ClientViolationCodes.INVALID_DURATION]
     * and a negative lease with the code [ClientViolationCodes.INVALID_LIMIT].
     *
     * @receiver the validation that collects the violations.
     * @since 1.0.0
     */
    override fun ValidationScope.validate() {
        if (ttl !in SessionBuilder.MIN_TTL..SessionBuilder.MAX_TTL) {
            fail(
                ::ttl,
                "must lie in ${SessionBuilder.MIN_TTL}..${SessionBuilder.MAX_TTL}",
                ClientViolationCodes.INVALID_DURATION,
            )
        }
        if (closeTimeout !in CLOSE_TIMEOUTS) {
            fail(
                ::closeTimeout,
                "must be at least 1ms and at most ${SessionBuilder.MAX_CLOSE_TIMEOUT}",
                ClientViolationCodes.INVALID_DURATION,
            )
        }
        if (lease < 0L) fail(::lease, "must not be negative", ClientViolationCodes.INVALID_LIMIT)
    }

    /**
     * Shows the settings.
     *
     * @return the settings as text.
     * @since 1.0.0
     */
    override fun toString(): String = "SessionSettings(ttl=$ttl, lease=$lease, closeTimeout=$closeTimeout)"

    private companion object {
        val CLOSE_TIMEOUTS: ClosedRange<Duration> = 1.milliseconds..SessionBuilder.MAX_CLOSE_TIMEOUT
    }
}
