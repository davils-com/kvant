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

package com.davils.kvant.core.auth

import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kvant.core.internal.request.RangeEnd
import kotlinx.io.bytestring.ByteString

/**
 * The keys a permission covers, used by [Roles.grantPermission] and [Roles.revokePermission].
 *
 * By default a permission covers the single key. A builder is not thread-safe and is used only inside its block.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class PermissionBuilder internal constructor() {
    internal var end: RangeEnd = RangeEnd.Single
        private set

    /**
     * Covers every key that starts with the key.
     *
     * @since 1.0.0
     */
    public fun prefix() {
        end = RangeEnd.Prefix
    }

    /**
     * Covers every key that is equal to or greater than the key.
     *
     * @since 1.0.0
     */
    public fun fromKey() {
        end = RangeEnd.FromKey
    }

    /**
     * Covers the keys from the key up to an end, exclusive.
     *
     * @param end the end of the range.
     * @since 1.0.0
     */
    public fun range(end: ByteString) {
        this.end = RangeEnd.Explicit(end)
    }
}
