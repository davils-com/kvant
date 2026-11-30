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
 * The message `etcdserverpb.WatchRequest` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object WatchRequestMessage : Schema("etcdserverpb.WatchRequest") {
    private const val REQUEST_UNION: String = "request_union"

    /**
     * The field `create_request` (1) of `etcdserverpb.WatchRequest`.
     *
     * @since 1.0.0
     */
    public val CREATE_REQUEST: Field = field(
        number = 1,
        name = "create_request",
        kind = FieldKind.MESSAGE,
        oneOf = REQUEST_UNION,
        target = { WatchCreateRequestMessage },
    )

    /**
     * The field `cancel_request` (2) of `etcdserverpb.WatchRequest`.
     *
     * @since 1.0.0
     */
    public val CANCEL_REQUEST: Field = field(
        number = 2,
        name = "cancel_request",
        kind = FieldKind.MESSAGE,
        oneOf = REQUEST_UNION,
        target = { WatchCancelRequestMessage },
    )

    /**
     * The field `progress_request` (3) of `etcdserverpb.WatchRequest`.
     *
     * @since 1.0.0
     */
    public val PROGRESS_REQUEST: Field = field(
        number = 3,
        name = "progress_request",
        kind = FieldKind.MESSAGE,
        oneOf = REQUEST_UNION,
        target = { WatchProgressRequestMessage },
    )
}
