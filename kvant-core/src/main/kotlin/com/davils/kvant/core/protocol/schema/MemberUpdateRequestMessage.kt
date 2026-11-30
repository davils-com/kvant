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
 * The message `etcdserverpb.MemberUpdateRequest` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object MemberUpdateRequestMessage : Schema("etcdserverpb.MemberUpdateRequest") {
    /**
     * The field `ID` (1) of `etcdserverpb.MemberUpdateRequest`: ID is the member ID of the member to update.
     *
     * @since 1.0.0
     */
    public val ID: Field = field(number = 1, name = "ID", kind = FieldKind.UINT64)

    /**
     * The field `peerURLs` (2) of `etcdserverpb.MemberUpdateRequest`: peerURLs is the new list of URLs the member
     * will use to communicate with the cluster.
     *
     * @since 1.0.0
     */
    public val PEER_URLS: Field = field(number = 2, name = "peerURLs", kind = FieldKind.STRING, isRepeated = true)
}
