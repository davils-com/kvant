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
 * The message `etcdserverpb.WatchResponse` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object WatchResponseMessage : Schema("etcdserverpb.WatchResponse") {
    /**
     * The field `header` (1) of `etcdserverpb.WatchResponse`.
     *
     * @since 1.0.0
     */
    public val HEADER: Field = field(
        number = 1,
        name = "header",
        kind = FieldKind.MESSAGE,
        target = { ResponseHeaderMessage },
    )

    /**
     * The field `watch_id` (2) of `etcdserverpb.WatchResponse`: watch_id is the ID of the watcher that corresponds
     * to the response.
     *
     * @since 1.0.0
     */
    public val WATCH_ID: Field = field(number = 2, name = "watch_id", kind = FieldKind.INT64)

    /**
     * The field `created` (3) of `etcdserverpb.WatchResponse`: created is set to true if the response is for a
     * create watch request. The client should record the watch_id and expect to receive events for the created
     * watcher from the same stream. All events sent to the created watcher will attach with the same watch_id.
     *
     * @since 1.0.0
     */
    public val CREATED: Field = field(number = 3, name = "created", kind = FieldKind.BOOL)

    /**
     * The field `canceled` (4) of `etcdserverpb.WatchResponse`: canceled is set to true if the response is for a
     * cancel watch request or if the start_revision has already been compacted. No further events will be sent to
     * the canceled watcher.
     *
     * @since 1.0.0
     */
    public val CANCELED: Field = field(number = 4, name = "canceled", kind = FieldKind.BOOL)

    /**
     * The field `compact_revision` (5) of `etcdserverpb.WatchResponse`: compact_revision is set to the minimum
     * index if a watcher tries to watch at a compacted index. This happens when creating a watcher at a compacted
     * revision or the watcher cannot catch up with the progress of the key-value store. The client should treat the
     * watcher as canceled and should not try to create any watcher with the same start_revision again.
     *
     * @since 1.0.0
     */
    public val COMPACT_REVISION: Field = field(number = 5, name = "compact_revision", kind = FieldKind.INT64)

    /**
     * The field `cancel_reason` (6) of `etcdserverpb.WatchResponse`: cancel_reason indicates the reason for
     * canceling the watcher.
     *
     * @since 1.0.0
     */
    public val CANCEL_REASON: Field = field(number = 6, name = "cancel_reason", kind = FieldKind.STRING)

    /**
     * The field `fragment` (7) of `etcdserverpb.WatchResponse`: framgment is true if large watch response was split
     * over multiple responses.
     *
     * @since 1.0.0
     */
    public val FRAGMENT: Field = field(number = 7, name = "fragment", kind = FieldKind.BOOL)

    /**
     * The field `events` (11) of `etcdserverpb.WatchResponse`.
     *
     * @since 1.0.0
     */
    public val EVENTS: Field = field(
        number = 11,
        name = "events",
        kind = FieldKind.MESSAGE,
        isRepeated = true,
        target = { EventMessage },
    )
}
