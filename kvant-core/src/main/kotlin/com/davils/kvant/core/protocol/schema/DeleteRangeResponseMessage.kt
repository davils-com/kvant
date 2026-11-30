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
 * The message `etcdserverpb.DeleteRangeResponse` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object DeleteRangeResponseMessage : Schema("etcdserverpb.DeleteRangeResponse") {
    /**
     * The field `header` (1) of `etcdserverpb.DeleteRangeResponse`.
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
     * The field `deleted` (2) of `etcdserverpb.DeleteRangeResponse`: deleted is the number of keys deleted by the
     * delete range request.
     *
     * @since 1.0.0
     */
    public val DELETED: Field = field(number = 2, name = "deleted", kind = FieldKind.INT64)

    /**
     * The field `prev_kvs` (3) of `etcdserverpb.DeleteRangeResponse`: if prev_kv is set in the request, the
     * previous key-value pairs will be returned.
     *
     * @since 1.0.0
     */
    public val PREV_KVS: Field = field(
        number = 3,
        name = "prev_kvs",
        kind = FieldKind.MESSAGE,
        isRepeated = true,
        target = { KeyValueMessage },
    )
}
