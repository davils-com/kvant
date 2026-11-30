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

import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Configures a [Session], such as `session(scope) { ttl = 30.seconds }`.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class SessionBuilder internal constructor() : ValidatingBuilder<SessionSettings>() {
    override val subject: String get() = "session"

    /**
     * How long the lease of the session outlives a client that stopped renewing it, from [MIN_TTL] to [MAX_TTL];
     * [DEFAULT_TTL] unless it is set. The client renews the lease a third of this time after each renewal.
     *
     * @since 1.0.0
     */
    public var ttl: Duration = DEFAULT_TTL
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * A lease the session takes over instead of granting its own, or `0` to grant one. A session that takes over the
     * lease of another live session holds the same locks and candidacies as that session.
     *
     * @since 1.0.0
     */
    public var lease: Long = 0L
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * How long closing the session waits for etcd to revoke its lease, from more than zero to [MAX_CLOSE_TIMEOUT];
     * [DEFAULT_CLOSE_TIMEOUT] unless it is set.
     *
     * @since 1.0.0
     */
    public var closeTimeout: Duration = DEFAULT_CLOSE_TIMEOUT
        set(value) {
            checkOpen()
            field = value
        }

    override fun assemble(): SessionSettings = SessionSettings(this)

    /**
     * The defaults and bounds of a session.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The time to live of a session unless it is set.
         *
         * @since 1.0.0
         */
        public val DEFAULT_TTL: Duration = 60.seconds

        /**
         * The shortest time to live; etcd extends shorter leases to about this anyway.
         *
         * @since 1.0.0
         */
        public val MIN_TTL: Duration = 2.seconds

        /**
         * The longest time to live of a lease etcd accepts.
         *
         * @since 1.0.0
         */
        public val MAX_TTL: Duration = 9_000_000_000L.seconds

        /**
         * How long closing waits for the revocation unless it is set.
         *
         * @since 1.0.0
         */
        public val DEFAULT_CLOSE_TIMEOUT: Duration = 5.seconds

        /**
         * The longest wait for the revocation when closing.
         *
         * @since 1.0.0
         */
        public val MAX_CLOSE_TIMEOUT: Duration = 60.seconds
    }
}
