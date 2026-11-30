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
 * The message `etcdserverpb.ResponseHeader` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object ResponseHeaderMessage : Schema("etcdserverpb.ResponseHeader") {
    /**
     * The field `cluster_id` (1) of `etcdserverpb.ResponseHeader`: cluster_id is the ID of the cluster which sent
     * the response.
     *
     * @since 1.0.0
     */
    public val CLUSTER_ID: Field = field(number = 1, name = "cluster_id", kind = FieldKind.UINT64)

    /**
     * The field `member_id` (2) of `etcdserverpb.ResponseHeader`: member_id is the ID of the member which sent the
     * response.
     *
     * @since 1.0.0
     */
    public val MEMBER_ID: Field = field(number = 2, name = "member_id", kind = FieldKind.UINT64)

    /**
     * The field `revision` (3) of `etcdserverpb.ResponseHeader`: revision is the key-value store revision when the
     * request was applied, and it's unset (so 0) in case of calls not interacting with key-value store. For watch
     * progress responses, the header.revision indicates progress. All future events received in this stream are
     * guaranteed to have a higher revision number than the header.revision number.
     *
     * @since 1.0.0
     */
    public val REVISION: Field = field(number = 3, name = "revision", kind = FieldKind.INT64)

    /**
     * The field `raft_term` (4) of `etcdserverpb.ResponseHeader`: raft_term is the raft term when the request was
     * applied.
     *
     * @since 1.0.0
     */
    public val RAFT_TERM: Field = field(number = 4, name = "raft_term", kind = FieldKind.UINT64)
}
