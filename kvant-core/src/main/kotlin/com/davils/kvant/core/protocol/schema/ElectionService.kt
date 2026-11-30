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
 * The methods of the gRPC service `v3electionpb.Election` of etcd.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 server/etcdserver/api/v3election/v3electionpb/v3election.proto",
)
public object ElectionService {
    private const val SERVICE: String = "v3electionpb.Election"

    /**
     * The method `v3electionpb.Election/Campaign`: Campaign waits to acquire leadership in an election, returning a
     * LeaderKey representing the leadership if successful. The LeaderKey can then be used to issue new values on
     * the election, transactionally guard API requests on leadership still being held, and resign from the
     * election.
     *
     * @since 1.0.0
     */
    public val CAMPAIGN: Rpc = Rpc(
        service = SERVICE,
        method = "Campaign",
        kind = RpcKind.UNARY,
        request = CampaignRequestMessage,
        response = CampaignResponseMessage,
    )

    /**
     * The method `v3electionpb.Election/Proclaim`: Proclaim updates the leader's posted value with a new value.
     *
     * @since 1.0.0
     */
    public val PROCLAIM: Rpc = Rpc(
        service = SERVICE,
        method = "Proclaim",
        kind = RpcKind.UNARY,
        request = ProclaimRequestMessage,
        response = ProclaimResponseMessage,
    )

    /**
     * The method `v3electionpb.Election/Leader`: Leader returns the current election proclamation, if any.
     *
     * @since 1.0.0
     */
    public val LEADER: Rpc = Rpc(
        service = SERVICE,
        method = "Leader",
        kind = RpcKind.UNARY,
        request = LeaderRequestMessage,
        response = LeaderResponseMessage,
    )

    /**
     * The method `v3electionpb.Election/Observe`: Observe streams election proclamations in-order as made by the
     * election's elected leaders.
     *
     * @since 1.0.0
     */
    public val OBSERVE: Rpc = Rpc(
        service = SERVICE,
        method = "Observe",
        kind = RpcKind.SERVER_STREAMING,
        request = LeaderRequestMessage,
        response = LeaderResponseMessage,
    )

    /**
     * The method `v3electionpb.Election/Resign`: Resign releases election leadership so other campaigners may
     * acquire leadership on the election.
     *
     * @since 1.0.0
     */
    public val RESIGN: Rpc = Rpc(
        service = SERVICE,
        method = "Resign",
        kind = RpcKind.UNARY,
        request = ResignRequestMessage,
        response = ResignResponseMessage,
    )
}
