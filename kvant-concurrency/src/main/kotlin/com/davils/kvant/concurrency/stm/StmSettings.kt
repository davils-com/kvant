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

@file:OptIn(DavilsInternal::class)

package com.davils.kvant.concurrency.stm

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kvant.core.ClientViolationCodes
import kotlinx.io.bytestring.ByteString

/**
 * The validated settings of a transaction of software transactional memory.
 *
 * @since 1.0.0
 */
public class StmSettings internal constructor(builder: StmBuilder) : Validatable {
    /**
     * How isolated the transaction is.
     *
     * @since 1.0.0
     */
    public val isolation: Isolation = builder.isolation

    /**
     * How often the transaction runs before it gives up.
     *
     * @since 1.0.0
     */
    public val maxAttempts: Int = builder.maxAttempts

    /**
     * The keys read before every attempt.
     *
     * @since 1.0.0
     */
    public val prefetched: List<ByteString> = builder.prefetched.immutableList()

    /**
     * Reports attempts or prefetched keys out of bounds with the code [ClientViolationCodes.INVALID_LIMIT].
     *
     * @receiver the validation that collects the violations.
     * @since 1.0.0
     */
    override fun ValidationScope.validate() {
        if (maxAttempts !in 1..StmBuilder.MAX_ATTEMPTS) {
            fail(::maxAttempts, "must lie in 1..${StmBuilder.MAX_ATTEMPTS}", ClientViolationCodes.INVALID_LIMIT)
        }
        if (prefetched.size > StmBuilder.MAX_PREFETCH) {
            fail(::prefetched, "must hold at most ${StmBuilder.MAX_PREFETCH} keys", ClientViolationCodes.INVALID_LIMIT)
        }
    }

    /**
     * Shows the settings, the prefetched keys only by their number.
     *
     * @return the settings as text.
     * @since 1.0.0
     */
    override fun toString(): String =
        "StmSettings(isolation=$isolation, maxAttempts=$maxAttempts, prefetched=${prefetched.size})"
}
