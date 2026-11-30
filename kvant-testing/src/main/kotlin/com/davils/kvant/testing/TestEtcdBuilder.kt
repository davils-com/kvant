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

package com.davils.kvant.testing

import com.davils.kore.core.annotation.DavilsDsl
import com.davils.krypt.tls.TlsContext
import kotlin.time.TimeSource

/**
 * The options of a [TestEtcd], used by [testEtcd].
 *
 * A builder is not thread-safe and is used only inside its block.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class TestEtcdBuilder internal constructor() {
    /**
     * How many members the cluster has, from 1 to [MAX_MEMBERS]; 1 unless it is set.
     *
     * @since 1.0.0
     */
    public var members: Int = 1

    /**
     * The version the members report, such as `3.7.4`; [DEFAULT_VERSION] unless it is set.
     *
     * @since 1.0.0
     */
    public var version: String = DEFAULT_VERSION

    /**
     * The time source leases expire by, such as a `TestTimeSource` of a test; the monotonic clock unless it is set.
     *
     * @since 1.0.0
     */
    public var timeSource: TimeSource = TimeSource.Monotonic

    /**
     * Whether the members listen on the loopback interface over TCP instead of in memory, so clients use the real
     * transport of kvant; `false` unless it is set or [tls] is set.
     *
     * @since 1.0.0
     */
    public var isServedOverNetwork: Boolean = false

    /**
     * The TLS of the members, a context of the server role that offers `h2`, or `null` for plaintext; setting it
     * serves the members over the network. Its client authentication decides whether the members ask for or require
     * client certificates.
     *
     * @since 1.0.0
     */
    public var tls: TlsContext? = null

    internal fun build(): TestEtcd {
        require(members in 1..MAX_MEMBERS) { "A test etcd has 1 to $MAX_MEMBERS members" }
        return TestEtcd(this)
    }

    /**
     * The defaults of a test etcd.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The version the members report unless another is set: `3.7.4`.
         *
         * @since 1.0.0
         */
        public const val DEFAULT_VERSION: String = "3.7.4"

        /**
         * The most members of a test etcd: 7.
         *
         * @since 1.0.0
         */
        public const val MAX_MEMBERS: Int = 7
    }
}
