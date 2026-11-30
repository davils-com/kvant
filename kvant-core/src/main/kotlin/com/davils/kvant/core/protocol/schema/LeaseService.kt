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
 * The methods of the gRPC service `etcdserverpb.Lease` of etcd.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object LeaseService {
    private const val SERVICE: String = "etcdserverpb.Lease"

    /**
     * The method `etcdserverpb.Lease/LeaseGrant`: LeaseGrant creates a lease which expires if the server does not
     * receive a keepAlive within a given time to live period. All keys attached to the lease will be expired and
     * deleted if the lease expires. Each expired key generates a delete event in the event history.
     *
     * @since 1.0.0
     */
    public val LEASE_GRANT: Rpc = Rpc(
        service = SERVICE,
        method = "LeaseGrant",
        kind = RpcKind.UNARY,
        request = LeaseGrantRequestMessage,
        response = LeaseGrantResponseMessage,
    )

    /**
     * The method `etcdserverpb.Lease/LeaseRevoke`: LeaseRevoke revokes a lease. All keys attached to the lease will
     * expire and be deleted.
     *
     * @since 1.0.0
     */
    public val LEASE_REVOKE: Rpc = Rpc(
        service = SERVICE,
        method = "LeaseRevoke",
        kind = RpcKind.UNARY,
        request = LeaseRevokeRequestMessage,
        response = LeaseRevokeResponseMessage,
    )

    /**
     * The method `etcdserverpb.Lease/LeaseKeepAlive`: LeaseKeepAlive keeps the lease alive by streaming keep alive
     * requests from the client to the server and streaming keep alive responses from the server to the client.
     *
     * @since 1.0.0
     */
    public val LEASE_KEEP_ALIVE: Rpc = Rpc(
        service = SERVICE,
        method = "LeaseKeepAlive",
        kind = RpcKind.BIDI_STREAMING,
        request = LeaseKeepAliveRequestMessage,
        response = LeaseKeepAliveResponseMessage,
    )

    /**
     * The method `etcdserverpb.Lease/LeaseTimeToLive`: LeaseTimeToLive retrieves lease information.
     *
     * @since 1.0.0
     */
    public val LEASE_TIME_TO_LIVE: Rpc = Rpc(
        service = SERVICE,
        method = "LeaseTimeToLive",
        kind = RpcKind.UNARY,
        request = LeaseTimeToLiveRequestMessage,
        response = LeaseTimeToLiveResponseMessage,
    )

    /**
     * The method `etcdserverpb.Lease/LeaseLeases`: LeaseLeases lists all existing leases.
     *
     * @since 1.0.0
     */
    public val LEASE_LEASES: Rpc = Rpc(
        service = SERVICE,
        method = "LeaseLeases",
        kind = RpcKind.UNARY,
        request = LeaseLeasesRequestMessage,
        response = LeaseLeasesResponseMessage,
    )
}
