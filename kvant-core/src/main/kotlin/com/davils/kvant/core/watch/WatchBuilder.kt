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

package com.davils.kvant.core.watch

import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kvant.core.internal.request.RangeEnd
import com.davils.kvant.core.internal.request.WatchSpec
import com.davils.kvant.core.internal.request.checkKey
import com.davils.kvant.core.internal.request.refuse
import kotlinx.io.bytestring.ByteString

/**
 * The options of a watch, used by [Watcher.watch].
 *
 * By default a watch follows the single key from the next revision on. A builder is not thread-safe and is used only
 * inside its block. A negative start revision is refused with [com.davils.kvant.core.ClientViolationCodes.INVALID_REQUEST].
 *
 * @since 1.0.0
 */
@DavilsDsl
public class WatchBuilder internal constructor() {
    private var end: RangeEnd = RangeEnd.Single

    /**
     * The revision to start at, inclusive, or `0` for the next change; a compacted revision fails the watch with
     * [com.davils.kvant.core.failure.EtcdFailure.Compacted].
     *
     * @since 1.0.0
     */
    public var startRevision: Long = 0L

    /**
     * Whether every event carries the key before the change; `false` unless it is set.
     *
     * @since 1.0.0
     */
    public var isPreviousReturned: Boolean = false

    /**
     * Whether writes are left out; `false` unless it is set.
     *
     * @since 1.0.0
     */
    public var isPutIgnored: Boolean = false

    /**
     * Whether deletions are left out; `false` unless it is set.
     *
     * @since 1.0.0
     */
    public var isDeleteIgnored: Boolean = false

    /**
     * Whether etcd sends notifications of progress while nothing changes, so the collector learns the revision it has
     * seen everything up to; `false` unless it is set.
     *
     * @since 1.0.0
     */
    public var isProgressNotified: Boolean = false

    /**
     * Whether the watch gets a stream of its own instead of sharing one with the other watches of the client, so a
     * slow collector of another watch can never hold it up; `false` unless it is set.
     *
     * @since 1.0.0
     */
    public var isIsolated: Boolean = false

    /**
     * Follows every key that starts with the key; an empty key follows every key.
     *
     * @since 1.0.0
     */
    public fun prefix() {
        end = RangeEnd.Prefix
    }

    /**
     * Follows every key that is equal to or greater than the key.
     *
     * @since 1.0.0
     */
    public fun fromKey() {
        end = RangeEnd.FromKey
    }

    /**
     * Follows the keys from the key up to an end, exclusive.
     *
     * @param end the end of the range.
     * @since 1.0.0
     */
    public fun range(end: ByteString) {
        this.end = RangeEnd.Explicit(end)
    }

    internal fun build(key: ByteString): WatchSpec {
        checkKey(key, end)
        refuse(startRevision >= 0L)
        return WatchSpec(
            key = key,
            end = end,
            startRevision = startRevision,
            isPreviousReturned = isPreviousReturned,
            isPutIgnored = isPutIgnored,
            isDeleteIgnored = isDeleteIgnored,
            isProgressNotified = isProgressNotified,
            isIsolated = isIsolated,
        )
    }
}
