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

package com.davils.kvant.core.kv

import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kvant.core.internal.request.DeleteSpec
import com.davils.kvant.core.internal.request.RangeEnd
import com.davils.kvant.core.internal.request.checkKey
import kotlinx.io.bytestring.ByteString

/**
 * The options of a deletion, used by [KeyValueStore.delete] and inside a transaction.
 *
 * By default a deletion removes the single key. A builder is not thread-safe and is used only inside its block. An
 * empty key without a range is refused with [com.davils.kvant.core.ClientViolationCodes.INVALID_REQUEST].
 *
 * @since 1.0.0
 */
@DavilsDsl
public class DeleteBuilder internal constructor() {
    private var end: RangeEnd = RangeEnd.Single

    /**
     * Whether the deleted keys are returned; `false` unless it is set.
     *
     * @since 1.0.0
     */
    public var isPreviousReturned: Boolean = false

    /**
     * Deletes every key that starts with the key; an empty key deletes every key.
     *
     * @since 1.0.0
     */
    public fun prefix() {
        end = RangeEnd.Prefix
    }

    /**
     * Deletes every key that is equal to or greater than the key.
     *
     * @since 1.0.0
     */
    public fun fromKey() {
        end = RangeEnd.FromKey
    }

    /**
     * Deletes the keys from the key up to an end, exclusive.
     *
     * @param end the end of the range.
     * @since 1.0.0
     */
    public fun range(end: ByteString) {
        this.end = RangeEnd.Explicit(end)
    }

    internal fun build(key: ByteString): DeleteSpec {
        checkKey(key, end)
        return DeleteSpec(key = key, end = end, isPreviousReturned = isPreviousReturned)
    }
}
