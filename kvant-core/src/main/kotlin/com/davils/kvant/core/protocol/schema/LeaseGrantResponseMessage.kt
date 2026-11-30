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
 * The message `etcdserverpb.LeaseGrantResponse` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object LeaseGrantResponseMessage : Schema("etcdserverpb.LeaseGrantResponse") {
    /**
     * The field `header` (1) of `etcdserverpb.LeaseGrantResponse`.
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
     * The field `ID` (2) of `etcdserverpb.LeaseGrantResponse`: ID is the lease ID for the granted lease.
     *
     * @since 1.0.0
     */
    public val ID: Field = field(number = 2, name = "ID", kind = FieldKind.INT64)

    /**
     * The field `TTL` (3) of `etcdserverpb.LeaseGrantResponse`: TTL is the server chosen lease time-to-live in
     * seconds.
     *
     * @since 1.0.0
     */
    public val TTL: Field = field(number = 3, name = "TTL", kind = FieldKind.INT64)

    /**
     * The field `error` (4) of `etcdserverpb.LeaseGrantResponse`.
     *
     * @since 1.0.0
     */
    public val ERROR: Field = field(number = 4, name = "error", kind = FieldKind.STRING)
}
