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
 * The message `etcdserverpb.RangeRequest` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object RangeRequestMessage : Schema("etcdserverpb.RangeRequest") {
    /**
     * The field `key` (1) of `etcdserverpb.RangeRequest`: key is the first key for the range. If range_end is not
     * given, the request only looks up key.
     *
     * @since 1.0.0
     */
    public val KEY: Field = field(number = 1, name = "key", kind = FieldKind.BYTES)

    /**
     * The field `range_end` (2) of `etcdserverpb.RangeRequest`: range_end is the upper bound on the requested range
     * (key, range_end). If range_end is '\0', the range is all keys >= key. If range_end is key plus one (e.g.,
     * "aa"+1 == "ab", "a\xff"+1 == "b"), then the range request gets all keys prefixed with key. If both key and
     * range_end are '\0', then the range request returns all keys.
     *
     * @since 1.0.0
     */
    public val RANGE_END: Field = field(number = 2, name = "range_end", kind = FieldKind.BYTES)

    /**
     * The field `limit` (3) of `etcdserverpb.RangeRequest`: limit is a limit on the number of keys returned for the
     * request. When limit is set to 0, it is treated as no limit.
     *
     * @since 1.0.0
     */
    public val LIMIT: Field = field(number = 3, name = "limit", kind = FieldKind.INT64)

    /**
     * The field `revision` (4) of `etcdserverpb.RangeRequest`: revision is the point-in-time of the key-value store
     * to use for the range. If revision is less or equal to zero, the range is over the newest key-value store. If
     * the revision has been compacted, ErrCompacted is returned as a response.
     *
     * @since 1.0.0
     */
    public val REVISION: Field = field(number = 4, name = "revision", kind = FieldKind.INT64)

    /**
     * The field `sort_order` (5) of `etcdserverpb.RangeRequest`: sort_order is the order for returned sorted
     * results.
     *
     * @since 1.0.0
     */
    public val SORT_ORDER: Field = field(number = 5, name = "sort_order", kind = FieldKind.ENUM)

    /**
     * The field `sort_target` (6) of `etcdserverpb.RangeRequest`: sort_target is the key-value field to use for
     * sorting.
     *
     * @since 1.0.0
     */
    public val SORT_TARGET: Field = field(number = 6, name = "sort_target", kind = FieldKind.ENUM)

    /**
     * The field `serializable` (7) of `etcdserverpb.RangeRequest`: serializable sets the range request to use
     * serializable member-local reads. Range requests are linearizable by default; linearizable requests have
     * higher latency and lower throughput than serializable requests but reflect the current consensus of the
     * cluster. For better performance, in exchange for possible stale reads, a serializable range request is served
     * locally without needing to reach consensus with other nodes in the cluster.
     *
     * @since 1.0.0
     */
    public val SERIALIZABLE: Field = field(number = 7, name = "serializable", kind = FieldKind.BOOL)

    /**
     * The field `keys_only` (8) of `etcdserverpb.RangeRequest`: keys_only when set returns only the keys and not
     * the values.
     *
     * @since 1.0.0
     */
    public val KEYS_ONLY: Field = field(number = 8, name = "keys_only", kind = FieldKind.BOOL)

    /**
     * The field `count_only` (9) of `etcdserverpb.RangeRequest`: count_only when set returns only the count of the
     * keys in the range.
     *
     * @since 1.0.0
     */
    public val COUNT_ONLY: Field = field(number = 9, name = "count_only", kind = FieldKind.BOOL)

    /**
     * The field `min_mod_revision` (10) of `etcdserverpb.RangeRequest`: min_mod_revision is the lower bound for
     * returned key mod revisions; all keys with lesser mod revisions will be filtered away.
     *
     * @since 1.0.0
     */
    public val MIN_MOD_REVISION: Field = field(number = 10, name = "min_mod_revision", kind = FieldKind.INT64)

    /**
     * The field `max_mod_revision` (11) of `etcdserverpb.RangeRequest`: max_mod_revision is the upper bound for
     * returned key mod revisions; all keys with greater mod revisions will be filtered away.
     *
     * @since 1.0.0
     */
    public val MAX_MOD_REVISION: Field = field(number = 11, name = "max_mod_revision", kind = FieldKind.INT64)

    /**
     * The field `min_create_revision` (12) of `etcdserverpb.RangeRequest`: min_create_revision is the lower bound
     * for returned key create revisions; all keys with lesser create revisions will be filtered away.
     *
     * @since 1.0.0
     */
    public val MIN_CREATE_REVISION: Field = field(number = 12, name = "min_create_revision", kind = FieldKind.INT64)

    /**
     * The field `max_create_revision` (13) of `etcdserverpb.RangeRequest`: max_create_revision is the upper bound
     * for returned key create revisions; all keys with greater create revisions will be filtered away.
     *
     * @since 1.0.0
     */
    public val MAX_CREATE_REVISION: Field = field(number = 13, name = "max_create_revision", kind = FieldKind.INT64)

    /**
     * The values of the enum `etcdserverpb.RangeRequest.SortOrder`.
     *
     * @since 1.0.0
     */
    public object SortOrder {
        /**
         * The value `NONE` (0).
         *
         * @since 1.0.0
         */
        public const val NONE: Long = 0L

        /**
         * The value `ASCEND` (1).
         *
         * @since 1.0.0
         */
        public const val ASCEND: Long = 1L

        /**
         * The value `DESCEND` (2).
         *
         * @since 1.0.0
         */
        public const val DESCEND: Long = 2L
    }

    /**
     * The values of the enum `etcdserverpb.RangeRequest.SortTarget`.
     *
     * @since 1.0.0
     */
    public object SortTarget {
        /**
         * The value `KEY` (0).
         *
         * @since 1.0.0
         */
        public const val KEY: Long = 0L

        /**
         * The value `VERSION` (1).
         *
         * @since 1.0.0
         */
        public const val VERSION: Long = 1L

        /**
         * The value `CREATE` (2).
         *
         * @since 1.0.0
         */
        public const val CREATE: Long = 2L

        /**
         * The value `MOD` (3).
         *
         * @since 1.0.0
         */
        public const val MOD: Long = 3L

        /**
         * The value `VALUE` (4).
         *
         * @since 1.0.0
         */
        public const val VALUE: Long = 4L
    }
}
