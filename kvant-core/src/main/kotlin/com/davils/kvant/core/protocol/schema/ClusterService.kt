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
import com.davils.kvant.core.protocol.Rpc
import com.davils.kvant.core.protocol.RpcKind

/**
 * The methods of the gRPC service `etcdserverpb.Cluster` of etcd.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object ClusterService {
    private const val SERVICE: String = "etcdserverpb.Cluster"

    /**
     * The method `etcdserverpb.Cluster/MemberAdd`: MemberAdd adds a member into the cluster.
     *
     * @since 1.0.0
     */
    public val MEMBER_ADD: Rpc = Rpc(
        service = SERVICE,
        method = "MemberAdd",
        kind = RpcKind.UNARY,
        request = MemberAddRequestMessage,
        response = MemberAddResponseMessage,
    )

    /**
     * The method `etcdserverpb.Cluster/MemberRemove`: MemberRemove removes an existing member from the cluster.
     *
     * @since 1.0.0
     */
    public val MEMBER_REMOVE: Rpc = Rpc(
        service = SERVICE,
        method = "MemberRemove",
        kind = RpcKind.UNARY,
        request = MemberRemoveRequestMessage,
        response = MemberRemoveResponseMessage,
    )

    /**
     * The method `etcdserverpb.Cluster/MemberUpdate`: MemberUpdate updates the member configuration.
     *
     * @since 1.0.0
     */
    public val MEMBER_UPDATE: Rpc = Rpc(
        service = SERVICE,
        method = "MemberUpdate",
        kind = RpcKind.UNARY,
        request = MemberUpdateRequestMessage,
        response = MemberUpdateResponseMessage,
    )

    /**
     * The method `etcdserverpb.Cluster/MemberList`: MemberList lists all the members in the cluster.
     *
     * @since 1.0.0
     */
    public val MEMBER_LIST: Rpc = Rpc(
        service = SERVICE,
        method = "MemberList",
        kind = RpcKind.UNARY,
        request = MemberListRequestMessage,
        response = MemberListResponseMessage,
    )

    /**
     * The method `etcdserverpb.Cluster/MemberPromote`: MemberPromote promotes a member from raft learner
     * (non-voting) to raft voting member.
     *
     * @since 1.0.0
     */
    public val MEMBER_PROMOTE: Rpc = Rpc(
        service = SERVICE,
        method = "MemberPromote",
        kind = RpcKind.UNARY,
        request = MemberPromoteRequestMessage,
        response = MemberPromoteResponseMessage,
    )
}
