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

package com.davils.kvant.sync

import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder

/**
 * Configures the guard of [ordered], such as `kv.ordered { maxAttempts = 5 }`.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class OrderingBuilder internal constructor() : ValidatingBuilder<OrderingSettings>() {
    override val subject: String get() = "ordering"

    /**
     * How often a read runs before a revision older than one seen fails it, from 1 to [MAX_ATTEMPTS];
     * [DEFAULT_MAX_ATTEMPTS] unless it is set. Another attempt usually reaches another member.
     *
     * @since 1.0.0
     */
    public var maxAttempts: Int = DEFAULT_MAX_ATTEMPTS
        set(value) {
            checkOpen()
            field = value
        }

    override fun assemble(): OrderingSettings = OrderingSettings(this)

    /**
     * The defaults and bounds of the guard.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * How often a read runs unless it is set.
         *
         * @since 1.0.0
         */
        public const val DEFAULT_MAX_ATTEMPTS: Int = 3

        /**
         * The most attempts of a read.
         *
         * @since 1.0.0
         */
        public const val MAX_ATTEMPTS: Int = 16
    }
}
