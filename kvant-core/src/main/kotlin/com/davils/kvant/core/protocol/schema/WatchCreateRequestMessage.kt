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

package com.davils.kvant.core.protocol.schema

import com.davils.kore.core.annotation.DavilsGenerated
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.protocol.Field
import com.davils.kvant.core.protocol.FieldKind
import com.davils.kvant.core.protocol.Schema

/**
 * The message `etcdserverpb.WatchCreateRequest` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object WatchCreateRequestMessage : Schema("etcdserverpb.WatchCreateRequest") {
    /**
     * The field `key` (1) of `etcdserverpb.WatchCreateRequest`: key is the key to register for watching.
     *
     * @since 1.0.0
     */
    public val KEY: Field = field(number = 1, name = "key", kind = FieldKind.BYTES)

    /**
     * The field `range_end` (2) of `etcdserverpb.WatchCreateRequest`: range_end is the end of the range (key,
     * range_end) to watch. If range_end is not given, only the key argument is watched. If range_end is equal to
     * '\0', all keys greater than or equal to the key argument are watched. If the range_end is one bit larger than
     * the given key, then all keys with the prefix (the given key) will be watched.
     *
     * @since 1.0.0
     */
    public val RANGE_END: Field = field(number = 2, name = "range_end", kind = FieldKind.BYTES)

    /**
     * The field `start_revision` (3) of `etcdserverpb.WatchCreateRequest`: start_revision is an optional revision
     * to watch from (inclusive). No start_revision is "now".
     *
     * @since 1.0.0
     */
    public val START_REVISION: Field = field(number = 3, name = "start_revision", kind = FieldKind.INT64)

    /**
     * The field `progress_notify` (4) of `etcdserverpb.WatchCreateRequest`: progress_notify is set so that the etcd
     * server will periodically send a WatchResponse with no events to the new watcher if there are no recent
     * events. It is useful when clients wish to recover a disconnected watcher starting from a recent known
     * revision. The etcd server may decide how often it will send notifications based on current load.
     *
     * @since 1.0.0
     */
    public val PROGRESS_NOTIFY: Field = field(number = 4, name = "progress_notify", kind = FieldKind.BOOL)

    /**
     * The field `filters` (5) of `etcdserverpb.WatchCreateRequest`: filters filter the events at server side before
     * it sends back to the watcher.
     *
     * @since 1.0.0
     */
    public val FILTERS: Field = field(number = 5, name = "filters", kind = FieldKind.ENUM, isRepeated = true)

    /**
     * The field `prev_kv` (6) of `etcdserverpb.WatchCreateRequest`: If prev_kv is set, created watcher gets the
     * previous KV before the event happens. If the previous KV is already compacted, nothing will be returned.
     *
     * @since 1.0.0
     */
    public val PREV_KV: Field = field(number = 6, name = "prev_kv", kind = FieldKind.BOOL)

    /**
     * The field `watch_id` (7) of `etcdserverpb.WatchCreateRequest`: If watch_id is provided and non-zero, it will
     * be assigned to this watcher. Since creating a watcher in etcd is not a synchronous operation, this can be
     * used ensure that ordering is correct when creating multiple watchers on the same stream. Creating a watcher
     * with an ID already in use on the stream will cause an error to be returned.
     *
     * @since 1.0.0
     */
    public val WATCH_ID: Field = field(number = 7, name = "watch_id", kind = FieldKind.INT64)

    /**
     * The field `fragment` (8) of `etcdserverpb.WatchCreateRequest`: fragment enables splitting large revisions
     * into multiple watch responses.
     *
     * @since 1.0.0
     */
    public val FRAGMENT: Field = field(number = 8, name = "fragment", kind = FieldKind.BOOL)

    /**
     * The values of the enum `etcdserverpb.WatchCreateRequest.FilterType`.
     *
     * @since 1.0.0
     */
    public object FilterType {
        /**
         * The value `NOPUT` (0): filter out put event.
         *
         * @since 1.0.0
         */
        public const val NOPUT: Long = 0L

        /**
         * The value `NODELETE` (1): filter out delete event.
         *
         * @since 1.0.0
         */
        public const val NODELETE: Long = 1L
    }
}
