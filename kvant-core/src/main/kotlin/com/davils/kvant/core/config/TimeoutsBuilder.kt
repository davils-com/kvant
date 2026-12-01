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

import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * The builder of [Timeouts], used by `timeouts { }` of a client.
 *
 * A builder is not thread-safe. Once it was evaluated, every change throws an [IllegalStateException].
 *
 * @since 1.0.0
 */
@DavilsDsl
public class TimeoutsBuilder internal constructor() : ValidatingBuilder<Timeouts>() {
    override val subject: String get() = "timeouts"

    /**
     * See [Timeouts.connect]; [DEFAULT_CONNECT] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var connect: Duration = DEFAULT_CONNECT
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [Timeouts.call]; [DEFAULT_CALL] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var call: Duration = DEFAULT_CALL
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [Timeouts.attempt]; [DEFAULT_ATTEMPT] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.1.0
     */
    public var attempt: Duration = DEFAULT_ATTEMPT
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [Timeouts.streamProbe]; [DEFAULT_STREAM_PROBE] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.1.0
     */
    public var streamProbe: Duration = DEFAULT_STREAM_PROBE
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [Timeouts.keepAliveTime]; [DEFAULT_KEEP_ALIVE_TIME] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var keepAliveTime: Duration = DEFAULT_KEEP_ALIVE_TIME
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [Timeouts.keepAliveTimeout]; [DEFAULT_KEEP_ALIVE_TIMEOUT] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var keepAliveTimeout: Duration = DEFAULT_KEEP_ALIVE_TIMEOUT
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [Timeouts.close]; [DEFAULT_CLOSE] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var close: Duration = DEFAULT_CLOSE
        set(value) {
            checkOpen()
            field = value
        }

    override fun assemble(): Timeouts = Timeouts(this)

    /**
     * The defaults of the timeouts.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The connect timeout unless another is set: 5 seconds.
         *
         * @since 1.0.0
         */
        public val DEFAULT_CONNECT: Duration = 5.seconds

        /**
         * The call timeout unless another is set: 15 seconds.
         *
         * @since 1.0.0
         */
        public val DEFAULT_CALL: Duration = 15.seconds

        /**
         * The timeout of one attempt unless another is set: 5 seconds.
         *
         * @since 1.1.0
         */
        public val DEFAULT_ATTEMPT: Duration = 5.seconds

        /**
         * The silence after which a stream is probed unless another is set: 10 seconds.
         *
         * @since 1.1.0
         */
        public val DEFAULT_STREAM_PROBE: Duration = 10.seconds

        /**
         * The keepalive time unless another is set: 30 seconds.
         *
         * @since 1.0.0
         */
        public val DEFAULT_KEEP_ALIVE_TIME: Duration = 30.seconds

        /**
         * The keepalive timeout unless another is set: 10 seconds.
         *
         * @since 1.0.0
         */
        public val DEFAULT_KEEP_ALIVE_TIMEOUT: Duration = 10.seconds

        /**
         * The close timeout unless another is set: 5 seconds.
         *
         * @since 1.0.0
         */
        public val DEFAULT_CLOSE: Duration = 5.seconds
    }
}
