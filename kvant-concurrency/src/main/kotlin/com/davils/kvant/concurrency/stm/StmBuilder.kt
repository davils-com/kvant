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

package com.davils.kvant.concurrency.stm

import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder
import kotlinx.io.bytestring.ByteString

/**
 * Configures a transaction of software transactional memory, such as `stm({ isolation = Isolation.SERIALIZABLE })`.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class StmBuilder internal constructor() : ValidatingBuilder<StmSettings>() {
    internal val prefetched: MutableList<ByteString> = mutableListOf()

    override val subject: String get() = "stm"

    /**
     * How isolated the transaction is; [Isolation.SERIALIZABLE_SNAPSHOT] unless it is set.
     *
     * @since 1.0.0
     */
    public var isolation: Isolation = Isolation.SERIALIZABLE_SNAPSHOT
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * How often the transaction runs before it gives up on conflicts, from 1 to [MAX_ATTEMPTS];
     * [DEFAULT_MAX_ATTEMPTS] unless it is set.
     *
     * @since 1.0.0
     */
    public var maxAttempts: Int = DEFAULT_MAX_ATTEMPTS
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * Reads keys before every attempt, so that their reads see the revision the attempt starts at; at most
     * [MAX_PREFETCH] keys in all.
     *
     * @param keys the keys.
     * @since 1.0.0
     */
    public fun prefetch(vararg keys: ByteString) {
        checkOpen()
        prefetched += keys
    }

    override fun assemble(): StmSettings = StmSettings(this)

    /**
     * The defaults and bounds of a transaction.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * How often a transaction runs unless it is set.
         *
         * @since 1.0.0
         */
        public const val DEFAULT_MAX_ATTEMPTS: Int = 16

        /**
         * The most attempts a transaction may make.
         *
         * @since 1.0.0
         */
        public const val MAX_ATTEMPTS: Int = 1024

        /**
         * The most keys a transaction may prefetch.
         *
         * @since 1.0.0
         */
        public const val MAX_PREFETCH: Int = 1024
    }
}
