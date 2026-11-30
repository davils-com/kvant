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
import com.davils.kvant.core.internal.request.refuse

/**
 * The options of a listing, used by [KeyValueStore.list].
 *
 * A listing reads all keys of a prefix in pages at one revision, so it sees one consistent state however long it
 * takes, as long as that revision is not compacted meanwhile. A builder is not thread-safe and is used only inside its
 * block.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class ListBuilder internal constructor() {
    /**
     * How many keys one page reads, from 1 to [MAX_PAGE_SIZE]; [DEFAULT_PAGE_SIZE] unless it is set.
     *
     * @since 1.0.0
     */
    public var pageSize: Int = DEFAULT_PAGE_SIZE

    /**
     * The revision to list at, or `0` for the revision of the first page.
     *
     * @since 1.0.0
     */
    public var revision: Long = 0L

    /**
     * Whether only the keys are read, without their values; `false` unless it is set.
     *
     * @since 1.0.0
     */
    public var isKeysOnly: Boolean = false

    /**
     * Whether the member may answer from its own state; `false` unless it is set.
     *
     * @since 1.0.0
     */
    public var isSerializable: Boolean = false

    internal fun checked(): ListBuilder {
        refuse(pageSize in 1..MAX_PAGE_SIZE && revision >= 0L)
        return this
    }

    /**
     * The bounds of a page.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * How many keys one page reads unless another size is set: 1000.
         *
         * @since 1.0.0
         */
        public const val DEFAULT_PAGE_SIZE: Int = 1000

        /**
         * The most keys of one page: 100000.
         *
         * @since 1.0.0
         */
        public const val MAX_PAGE_SIZE: Int = 100_000
    }
}
