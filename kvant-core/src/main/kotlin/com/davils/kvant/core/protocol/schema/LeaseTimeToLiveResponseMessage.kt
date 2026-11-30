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
 * The message `etcdserverpb.LeaseTimeToLiveResponse` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object LeaseTimeToLiveResponseMessage : Schema("etcdserverpb.LeaseTimeToLiveResponse") {
    /**
     * The field `header` (1) of `etcdserverpb.LeaseTimeToLiveResponse`.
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
     * The field `ID` (2) of `etcdserverpb.LeaseTimeToLiveResponse`: ID is the lease ID from the keep alive request.
     *
     * @since 1.0.0
     */
    public val ID: Field = field(number = 2, name = "ID", kind = FieldKind.INT64)

    /**
     * The field `TTL` (3) of `etcdserverpb.LeaseTimeToLiveResponse`: TTL is the remaining TTL in seconds for the
     * lease; the lease will expire in under TTL+1 seconds.
     *
     * @since 1.0.0
     */
    public val TTL: Field = field(number = 3, name = "TTL", kind = FieldKind.INT64)

    /**
     * The field `grantedTTL` (4) of `etcdserverpb.LeaseTimeToLiveResponse`: GrantedTTL is the initial granted time
     * in seconds upon lease creation/renewal.
     *
     * @since 1.0.0
     */
    public val GRANTED_TTL: Field = field(number = 4, name = "grantedTTL", kind = FieldKind.INT64)

    /**
     * The field `keys` (5) of `etcdserverpb.LeaseTimeToLiveResponse`: Keys is the list of keys attached to this
     * lease.
     *
     * @since 1.0.0
     */
    public val KEYS: Field = field(number = 5, name = "keys", kind = FieldKind.BYTES, isRepeated = true)
}
