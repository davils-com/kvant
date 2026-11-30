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

import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kvant.core.Limits
import com.davils.kvant.core.internal.checkDuration
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * The times a client waits.
 *
 * Timeouts are immutable and safe to share between threads.
 *
 * @since 1.0.0
 */
public class Timeouts internal constructor(builder: TimeoutsBuilder) : Validatable {
    /**
     * How long a call waits for a member it can send to, over every member and every attempt.
     *
     * @since 1.0.0
     */
    public val connect: Duration = builder.connect

    /**
     * How long a unary call may take in total, its retries included; a stream is not bounded by it.
     *
     * @since 1.0.0
     */
    public val call: Duration = builder.call

    /**
     * How long a connection may stay silent before HTTP/2 pings it; at least
     * [Limits.MIN_KEEPALIVE_MILLIS] milliseconds, because etcd closes a connection that pings more often.
     *
     * @since 1.0.0
     */
    public val keepAliveTime: Duration = builder.keepAliveTime

    /**
     * How long a ping may wait for its answer before the connection is closed as dead.
     *
     * @since 1.0.0
     */
    public val keepAliveTimeout: Duration = builder.keepAliveTimeout

    /**
     * How long closing a client waits for its calls and streams to end before it cuts them off.
     *
     * @since 1.0.0
     */
    public val close: Duration = builder.close

    /**
     * Reports a timeout that is not positive and finite, and a keepalive time below [Limits.MIN_KEEPALIVE_MILLIS],
     * with the code [com.davils.kvant.core.ClientViolationCodes.INVALID_DURATION].
     *
     * @receiver the validation that collects the violations.
     * @since 1.0.0
     */
    override fun ValidationScope.validate() {
        checkDuration(::connect, connect)
        checkDuration(::call, call)
        checkDuration(
            property = ::keepAliveTime,
            value = keepAliveTime,
            minimum = Limits.MIN_KEEPALIVE_MILLIS.milliseconds,
        )
        checkDuration(::keepAliveTimeout, keepAliveTimeout)
        checkDuration(::close, close)
    }

    /**
     * Shows every timeout.
     *
     * @return the timeouts as text.
     * @since 1.0.0
     */
    override fun toString(): String = "Timeouts(connect=$connect, call=$call, keepAliveTime=$keepAliveTime, " +
        "keepAliveTimeout=$keepAliveTimeout, close=$close)"
}
