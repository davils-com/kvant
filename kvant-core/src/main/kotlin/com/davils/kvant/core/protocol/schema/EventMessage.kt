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
 * The message `mvccpb.Event` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/mvccpb/kv.proto",
)
public object EventMessage : Schema("mvccpb.Event") {
    /**
     * The field `type` (1) of `mvccpb.Event`: type is the kind of event. If type is a PUT, it indicates new data
     * has been stored to the key. If type is a DELETE, it indicates the key was deleted.
     *
     * @since 1.0.0
     */
    public val TYPE: Field = field(number = 1, name = "type", kind = FieldKind.ENUM)

    /**
     * The field `kv` (2) of `mvccpb.Event`: kv holds the KeyValue for the event. A PUT event contains current kv
     * pair. A PUT event with kv.Version=1 indicates the creation of a key. A DELETE/EXPIRE event contains the
     * deleted key with its modification revision set to the revision of deletion.
     *
     * @since 1.0.0
     */
    public val KV: Field = field(number = 2, name = "kv", kind = FieldKind.MESSAGE, target = { KeyValueMessage })

    /**
     * The field `prev_kv` (3) of `mvccpb.Event`: prev_kv holds the key-value pair before the event happens.
     *
     * @since 1.0.0
     */
    public val PREV_KV: Field = field(
        number = 3,
        name = "prev_kv",
        kind = FieldKind.MESSAGE,
        target = { KeyValueMessage },
    )

    /**
     * The values of the enum `mvccpb.Event.EventType`.
     *
     * @since 1.0.0
     */
    public object EventType {
        /**
         * The value `PUT` (0).
         *
         * @since 1.0.0
         */
        public const val PUT: Long = 0L

        /**
         * The value `DELETE` (1).
         *
         * @since 1.0.0
         */
        public const val DELETE: Long = 1L
    }
}
