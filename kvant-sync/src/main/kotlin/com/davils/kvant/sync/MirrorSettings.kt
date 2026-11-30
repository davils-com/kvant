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

import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.kv.ListBuilder

/**
 * The validated settings of a mirror.
 *
 * @since 1.0.0
 */
public class MirrorSettings internal constructor(builder: MirrorBuilder) : Validatable {
    /**
     * How many keys one page of the snapshot reads.
     *
     * @since 1.0.0
     */
    public val pageSize: Int = builder.pageSize

    /**
     * The revision of the snapshot, or `0` for the latest one.
     *
     * @since 1.0.0
     */
    public val revision: Long = builder.revision

    /**
     * Whether a change carries the value before it.
     *
     * @since 1.0.0
     */
    public val isPreviousReturned: Boolean = builder.isPreviousReturned

    /**
     * Reports a page size out of bounds or a negative revision with the code [ClientViolationCodes.INVALID_LIMIT].
     *
     * @receiver the validation that collects the violations.
     * @since 1.0.0
     */
    override fun ValidationScope.validate() {
        if (pageSize !in 1..ListBuilder.MAX_PAGE_SIZE) {
            fail(::pageSize, "must lie in 1..${ListBuilder.MAX_PAGE_SIZE}", ClientViolationCodes.INVALID_LIMIT)
        }
        if (revision < 0L) fail(::revision, "must not be negative", ClientViolationCodes.INVALID_LIMIT)
    }

    /**
     * Shows the settings.
     *
     * @return the settings as text.
     * @since 1.0.0
     */
    override fun toString(): String =
        "MirrorSettings(pageSize=$pageSize, revision=$revision, isPreviousReturned=$isPreviousReturned)"
}
