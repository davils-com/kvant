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
 * The message `etcdserverpb.RangeResponse` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object RangeResponseMessage : Schema("etcdserverpb.RangeResponse") {
    /**
     * The field `header` (1) of `etcdserverpb.RangeResponse`.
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
     * The field `kvs` (2) of `etcdserverpb.RangeResponse`: kvs is the list of key-value pairs matched by the range
     * request. kvs is empty when count is requested.
     *
     * @since 1.0.0
     */
    public val KVS: Field = field(
        number = 2,
        name = "kvs",
        kind = FieldKind.MESSAGE,
        isRepeated = true,
        target = { KeyValueMessage },
    )

    /**
     * The field `more` (3) of `etcdserverpb.RangeResponse`: more indicates if there are more keys to return in the
     * requested range.
     *
     * @since 1.0.0
     */
    public val MORE: Field = field(number = 3, name = "more", kind = FieldKind.BOOL)

    /**
     * The field `count` (4) of `etcdserverpb.RangeResponse`: count is set to the actual number of keys within the
     * range when requested. Unlike Kvs, it is unaffected by limits and filters (e.g., Min/Max, Create/Modify,
     * Revisions) and reflects the full count within the specified range.
     *
     * @since 1.0.0
     */
    public val COUNT: Field = field(number = 4, name = "count", kind = FieldKind.INT64)
}
