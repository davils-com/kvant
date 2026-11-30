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
 * The message `authpb.Permission` of the etcd API.
 *
 * Permission is a single entity.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/authpb/auth.proto",
)
public object PermissionMessage : Schema("authpb.Permission") {
    /**
     * The field `permType` (1) of `authpb.Permission`.
     *
     * @since 1.0.0
     */
    public val PERM_TYPE: Field = field(number = 1, name = "permType", kind = FieldKind.ENUM)

    /**
     * The field `key` (2) of `authpb.Permission`.
     *
     * @since 1.0.0
     */
    public val KEY: Field = field(number = 2, name = "key", kind = FieldKind.BYTES)

    /**
     * The field `range_end` (3) of `authpb.Permission`.
     *
     * @since 1.0.0
     */
    public val RANGE_END: Field = field(number = 3, name = "range_end", kind = FieldKind.BYTES)

    /**
     * The values of the enum `authpb.Permission.Type`.
     *
     * @since 1.0.0
     */
    public object Type {
        /**
         * The value `READ` (0).
         *
         * @since 1.0.0
         */
        public const val READ: Long = 0L

        /**
         * The value `WRITE` (1).
         *
         * @since 1.0.0
         */
        public const val WRITE: Long = 1L

        /**
         * The value `READWRITE` (2).
         *
         * @since 1.0.0
         */
        public const val READWRITE: Long = 2L
    }
}
