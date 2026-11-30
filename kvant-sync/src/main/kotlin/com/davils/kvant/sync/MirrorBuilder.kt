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
import com.davils.kvant.core.kv.ListBuilder

/**
 * Configures a mirror, such as `mirror(prefix) { pageSize = 500 }`.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class MirrorBuilder internal constructor() : ValidatingBuilder<MirrorSettings>() {
    override val subject: String get() = "mirror"

    /**
     * How many keys one page of the snapshot reads, from 1 to [ListBuilder.MAX_PAGE_SIZE];
     * [ListBuilder.DEFAULT_PAGE_SIZE] unless it is set.
     *
     * @since 1.0.0
     */
    public var pageSize: Int = ListBuilder.DEFAULT_PAGE_SIZE
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The revision of the snapshot, or `0` for the latest one; a revision etcd compacted fails the mirror.
     *
     * @since 1.0.0
     */
    public var revision: Long = 0L
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * Whether a change carries the value before it.
     *
     * @since 1.0.0
     */
    public var isPreviousReturned: Boolean = false
        set(value) {
            checkOpen()
            field = value
        }

    override fun assemble(): MirrorSettings = MirrorSettings(this)
}
