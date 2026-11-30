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
import com.davils.kvant.core.internal.request.PutSpec
import com.davils.kvant.core.internal.request.refuse
import kotlinx.io.bytestring.ByteString

/**
 * The options of a write, used by [KeyValueStore.put] and inside a transaction.
 *
 * A builder is not thread-safe and is used only inside its block. An empty key, a negative lease, or a value or lease
 * that is set while it is ignored is refused with [com.davils.kvant.core.ClientViolationCodes.INVALID_REQUEST] before
 * anything is sent.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class PutBuilder internal constructor() {
    /**
     * The ID of the lease to attach the key to, or `0` for none; `0` unless it is set.
     *
     * @since 1.0.0
     */
    public var lease: Long = 0L

    /**
     * Whether the key before the write is returned; `false` unless it is set.
     *
     * @since 1.0.0
     */
    public var isPreviousReturned: Boolean = false

    /**
     * Whether the current value is kept and only the lease is changed; the value of the write must then be empty.
     *
     * @since 1.0.0
     */
    public var isValueIgnored: Boolean = false

    /**
     * Whether the current lease is kept and only the value is changed; [lease] must then be `0`.
     *
     * @since 1.0.0
     */
    public var isLeaseIgnored: Boolean = false

    internal fun build(key: ByteString, value: ByteString): PutSpec {
        val isValueValid = !isValueIgnored || value.size == 0
        val isLeaseValid = lease >= 0L && (!isLeaseIgnored || lease == 0L)
        refuse(key.size > 0 && isValueValid && isLeaseValid)
        return PutSpec(
            key = key,
            value = value,
            lease = lease,
            isPreviousReturned = isPreviousReturned,
            isValueIgnored = isValueIgnored,
            isLeaseIgnored = isLeaseIgnored,
        )
    }
}
