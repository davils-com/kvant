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
import com.davils.kvant.core.internal.request.RangeEnd
import com.davils.kvant.core.internal.request.RangeSpec
import com.davils.kvant.core.internal.request.RevisionBounds
import com.davils.kvant.core.internal.request.checkKey
import com.davils.kvant.core.internal.request.refuse
import kotlinx.io.bytestring.ByteString

/**
 * The options of a read, used by [KeyValueStore.get] and inside a transaction.
 *
 * By default a read returns the single key at the latest revision, linearizably, without a limit. A builder is not
 * thread-safe and is used only inside its block. A negative limit or revision is refused with
 * [com.davils.kvant.core.ClientViolationCodes.INVALID_REQUEST] before anything is sent.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class GetBuilder internal constructor() {
    private var end: RangeEnd = RangeEnd.Single

    /**
     * The most keys to return, or `0` for no limit; `0` unless it is set.
     *
     * @since 1.0.0
     */
    public var limit: Long = 0L

    /**
     * The revision to read at, or `0` for the latest; a compacted revision fails with
     * [com.davils.kvant.core.failure.EtcdFailure.Compacted].
     *
     * @since 1.0.0
     */
    public var revision: Long = 0L

    /**
     * Whether the member may answer from its own state without asking the leader, which is faster but may be stale;
     * `false` unless it is set.
     *
     * @since 1.0.0
     */
    public var isSerializable: Boolean = false

    /**
     * Whether only the keys are returned, without their values; `false` unless it is set.
     *
     * @since 1.0.0
     */
    public var isKeysOnly: Boolean = false

    /**
     * Whether only the number of the keys is returned; `false` unless it is set.
     *
     * @since 1.0.0
     */
    public var isCountOnly: Boolean = false

    /**
     * By which property the keys are sorted; [SortTarget.KEY] unless it is set.
     *
     * @since 1.0.0
     */
    public var sortTarget: SortTarget = SortTarget.KEY

    /**
     * In which order the keys are sorted; [SortOrder.NONE] unless it is set.
     *
     * @since 1.0.0
     */
    public var sortOrder: SortOrder = SortOrder.NONE

    /**
     * Returns only keys last changed at or after this revision, or `0` for no bound.
     *
     * @since 1.0.0
     */
    public var minModRevision: Long = 0L

    /**
     * Returns only keys last changed at or before this revision, or `0` for no bound.
     *
     * @since 1.0.0
     */
    public var maxModRevision: Long = 0L

    /**
     * Returns only keys created at or after this revision, or `0` for no bound.
     *
     * @since 1.0.0
     */
    public var minCreateRevision: Long = 0L

    /**
     * Returns only keys created at or before this revision, or `0` for no bound.
     *
     * @since 1.0.0
     */
    public var maxCreateRevision: Long = 0L

    /**
     * Reads every key that starts with the key; an empty key reads every key.
     *
     * @since 1.0.0
     */
    public fun prefix() {
        end = RangeEnd.Prefix
    }

    /**
     * Reads every key that is equal to or greater than the key.
     *
     * @since 1.0.0
     */
    public fun fromKey() {
        end = RangeEnd.FromKey
    }

    /**
     * Reads the keys from the key up to an end, exclusive.
     *
     * @param end the end of the range, compared byte by byte.
     * @since 1.0.0
     */
    public fun range(end: ByteString) {
        this.end = RangeEnd.Explicit(end)
    }

    /**
     * Sorts the keys, such as `sort(SortTarget.MOD, SortOrder.DESCEND)`.
     *
     * @param target by which property.
     * @param order in which order.
     * @since 1.0.0
     */
    public fun sort(target: SortTarget, order: SortOrder) {
        sortTarget = target
        sortOrder = order
    }

    internal fun build(key: ByteString): RangeSpec {
        checkKey(key, end)
        val bounds = RevisionBounds(
            minModRevision = minModRevision,
            maxModRevision = maxModRevision,
            minCreateRevision = minCreateRevision,
            maxCreateRevision = maxCreateRevision,
        )
        refuse(limit >= 0L && revision >= 0L && bounds.all.all { bound -> bound >= 0L })
        return RangeSpec(
            key = key,
            end = end,
            limit = limit,
            revision = revision,
            isSerializable = isSerializable,
            isKeysOnly = isKeysOnly,
            isCountOnly = isCountOnly,
            sortTarget = sortTarget,
            sortOrder = sortOrder,
            revisions = bounds,
        )
    }
}
