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
import kotlinx.coroutines.flow.Flow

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

    /**
     * Whether the mirror reports [MirrorEvent.Progress] after [MirrorEvent.Synced]: etcd notifies the progress of the
     * watch while nothing changes, and every request of the client to report progress is answered; `false` unless it
     * is set.
     *
     * @since 1.2.0
     */
    public var isProgressNotified: Boolean = false
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * Whether the watch of the mirror gets a stream of its own instead of sharing one with the other watches of the
     * client, so a slow collector of another watch never holds the mirror up and its [progressRequests] notify no
     * other watch; `false` unless it is set.
     *
     * @since 1.2.0
     */
    public var isIsolated: Boolean = false
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The most keys the snapshot may hold, from 1 to [MAX_KEYS]; [DEFAULT_MAX_KEYS] unless it is set. One key past
     * the bound fails the mirror with [com.davils.kvant.core.ClientViolationCodes.TOO_MANY_KEYS] before that key is
     * emitted; the snapshot is never truncated. Changes after [MirrorEvent.Synced] are not counted.
     *
     * @since 1.2.0
     */
    public var maxKeys: Int = DEFAULT_MAX_KEYS
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The revision the warm history starts after, or `0` for none; not negative and, with a [revision], not past it.
     *
     * Every change of the prefix in `(historyFrom, snapshot revision]` is emitted as [MirrorEvent.History] after the
     * keys of the snapshot and before [MirrorEvent.Synced], in the order of the revisions, so a consumer can serve the
     * changes since `historyFrom` without reading the snapshot again. When etcd compacted a revision of that range
     * before the first change of it arrived, the history is skipped and the mirror carries on without it; a
     * compaction after a change of the history arrived fails the mirror, so the history is either complete or empty.
     *
     * @since 1.2.0
     */
    public var historyFrom: Long = 0L
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * Asks etcd for a notification of progress on the stream of the mirror at every element, for as long as the
     * mirror is collected; `null`, for no requests, unless it is set. Answers are reported as [MirrorEvent.Progress]
     * once the mirror is synced and [isProgressNotified] is set; see
     * [com.davils.kvant.core.watch.WatchBuilder.progressRequests].
     *
     * @since 1.2.0
     */
    public var progressRequests: Flow<Unit>? = null
        set(value) {
            checkOpen()
            field = value
        }

    override fun assemble(): MirrorSettings = MirrorSettings(this)

    /**
     * The defaults and bounds of a mirror.
     *
     * @since 1.2.0
     */
    public companion object {
        /**
         * The most keys of a snapshot unless it is set.
         *
         * @since 1.2.0
         */
        public const val DEFAULT_MAX_KEYS: Int = 1_000_000

        /**
         * The highest bound of the keys of a snapshot.
         *
         * @since 1.2.0
         */
        public const val MAX_KEYS: Int = 100_000_000
    }
}
