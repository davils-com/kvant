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
 * The message `etcdserverpb.RequestOp` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object RequestOpMessage : Schema("etcdserverpb.RequestOp") {
    private const val REQUEST: String = "request"

    /**
     * The field `request_range` (1) of `etcdserverpb.RequestOp`.
     *
     * @since 1.0.0
     */
    public val REQUEST_RANGE: Field = field(
        number = 1,
        name = "request_range",
        kind = FieldKind.MESSAGE,
        oneOf = REQUEST,
        target = { RangeRequestMessage },
    )

    /**
     * The field `request_put` (2) of `etcdserverpb.RequestOp`.
     *
     * @since 1.0.0
     */
    public val REQUEST_PUT: Field = field(
        number = 2,
        name = "request_put",
        kind = FieldKind.MESSAGE,
        oneOf = REQUEST,
        target = { PutRequestMessage },
    )

    /**
     * The field `request_delete_range` (3) of `etcdserverpb.RequestOp`.
     *
     * @since 1.0.0
     */
    public val REQUEST_DELETE_RANGE: Field = field(
        number = 3,
        name = "request_delete_range",
        kind = FieldKind.MESSAGE,
        oneOf = REQUEST,
        target = { DeleteRangeRequestMessage },
    )

    /**
     * The field `request_txn` (4) of `etcdserverpb.RequestOp`.
     *
     * @since 1.0.0
     */
    public val REQUEST_TXN: Field = field(
        number = 4,
        name = "request_txn",
        kind = FieldKind.MESSAGE,
        oneOf = REQUEST,
        target = { TxnRequestMessage },
    )
}
