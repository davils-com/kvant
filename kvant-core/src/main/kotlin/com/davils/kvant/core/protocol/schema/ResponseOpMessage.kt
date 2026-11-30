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
 * The message `etcdserverpb.ResponseOp` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object ResponseOpMessage : Schema("etcdserverpb.ResponseOp") {
    private const val RESPONSE: String = "response"

    /**
     * The field `response_range` (1) of `etcdserverpb.ResponseOp`.
     *
     * @since 1.0.0
     */
    public val RESPONSE_RANGE: Field = field(
        number = 1,
        name = "response_range",
        kind = FieldKind.MESSAGE,
        oneOf = RESPONSE,
        target = { RangeResponseMessage },
    )

    /**
     * The field `response_put` (2) of `etcdserverpb.ResponseOp`.
     *
     * @since 1.0.0
     */
    public val RESPONSE_PUT: Field = field(
        number = 2,
        name = "response_put",
        kind = FieldKind.MESSAGE,
        oneOf = RESPONSE,
        target = { PutResponseMessage },
    )

    /**
     * The field `response_delete_range` (3) of `etcdserverpb.ResponseOp`.
     *
     * @since 1.0.0
     */
    public val RESPONSE_DELETE_RANGE: Field = field(
        number = 3,
        name = "response_delete_range",
        kind = FieldKind.MESSAGE,
        oneOf = RESPONSE,
        target = { DeleteRangeResponseMessage },
    )

    /**
     * The field `response_txn` (4) of `etcdserverpb.ResponseOp`.
     *
     * @since 1.0.0
     */
    public val RESPONSE_TXN: Field = field(
        number = 4,
        name = "response_txn",
        kind = FieldKind.MESSAGE,
        oneOf = RESPONSE,
        target = { TxnResponseMessage },
    )
}
