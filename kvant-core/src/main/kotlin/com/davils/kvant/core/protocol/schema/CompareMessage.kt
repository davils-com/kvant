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
 * The message `etcdserverpb.Compare` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object CompareMessage : Schema("etcdserverpb.Compare") {
    private const val TARGET_UNION: String = "target_union"

    /**
     * The field `result` (1) of `etcdserverpb.Compare`: result is logical comparison operation for this comparison.
     *
     * @since 1.0.0
     */
    public val RESULT: Field = field(number = 1, name = "result", kind = FieldKind.ENUM)

    /**
     * The field `target` (2) of `etcdserverpb.Compare`: target is the key-value field to inspect for the
     * comparison.
     *
     * @since 1.0.0
     */
    public val TARGET: Field = field(number = 2, name = "target", kind = FieldKind.ENUM)

    /**
     * The field `key` (3) of `etcdserverpb.Compare`: key is the subject key for the comparison operation.
     *
     * @since 1.0.0
     */
    public val KEY: Field = field(number = 3, name = "key", kind = FieldKind.BYTES)

    /**
     * The field `version` (4) of `etcdserverpb.Compare`: version is the version of the given key.
     *
     * @since 1.0.0
     */
    public val VERSION: Field = field(number = 4, name = "version", kind = FieldKind.INT64, oneOf = TARGET_UNION)

    /**
     * The field `create_revision` (5) of `etcdserverpb.Compare`: create_revision is the creation revision of the
     * given key.
     *
     * @since 1.0.0
     */
    public val CREATE_REVISION: Field = field(
        number = 5,
        name = "create_revision",
        kind = FieldKind.INT64,
        oneOf = TARGET_UNION,
    )

    /**
     * The field `mod_revision` (6) of `etcdserverpb.Compare`: mod_revision is the last modified revision of the
     * given key.
     *
     * @since 1.0.0
     */
    public val MOD_REVISION: Field = field(
        number = 6,
        name = "mod_revision",
        kind = FieldKind.INT64,
        oneOf = TARGET_UNION,
    )

    /**
     * The field `value` (7) of `etcdserverpb.Compare`: value is the value of the given key, in bytes.
     *
     * @since 1.0.0
     */
    public val VALUE: Field = field(number = 7, name = "value", kind = FieldKind.BYTES, oneOf = TARGET_UNION)

    /**
     * The field `lease` (8) of `etcdserverpb.Compare`: lease is the lease id of the given key.
     *
     * @since 1.0.0
     */
    public val LEASE: Field = field(number = 8, name = "lease", kind = FieldKind.INT64, oneOf = TARGET_UNION)

    /**
     * The field `range_end` (64) of `etcdserverpb.Compare`: range_end compares the given target to all keys in the
     * range (key, range_end). See RangeRequest for more details on key ranges.
     *
     * @since 1.0.0
     */
    public val RANGE_END: Field = field(number = 64, name = "range_end", kind = FieldKind.BYTES)

    /**
     * The values of the enum `etcdserverpb.Compare.CompareResult`.
     *
     * @since 1.0.0
     */
    public object CompareResult {
        /**
         * The value `EQUAL` (0).
         *
         * @since 1.0.0
         */
        public const val EQUAL: Long = 0L

        /**
         * The value `GREATER` (1).
         *
         * @since 1.0.0
         */
        public const val GREATER: Long = 1L

        /**
         * The value `LESS` (2).
         *
         * @since 1.0.0
         */
        public const val LESS: Long = 2L

        /**
         * The value `NOT_EQUAL` (3).
         *
         * @since 1.0.0
         */
        public const val NOT_EQUAL: Long = 3L
    }

    /**
     * The values of the enum `etcdserverpb.Compare.CompareTarget`.
     *
     * @since 1.0.0
     */
    public object CompareTarget {
        /**
         * The value `VERSION` (0).
         *
         * @since 1.0.0
         */
        public const val VERSION: Long = 0L

        /**
         * The value `CREATE` (1).
         *
         * @since 1.0.0
         */
        public const val CREATE: Long = 1L

        /**
         * The value `MOD` (2).
         *
         * @since 1.0.0
         */
        public const val MOD: Long = 2L

        /**
         * The value `VALUE` (3).
         *
         * @since 1.0.0
         */
        public const val VALUE: Long = 3L

        /**
         * The value `LEASE` (4).
         *
         * @since 1.0.0
         */
        public const val LEASE: Long = 4L
    }
}
