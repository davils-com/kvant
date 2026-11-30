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
 * The methods of the gRPC service `etcdserverpb.Maintenance` of etcd.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object MaintenanceService {
    private const val SERVICE: String = "etcdserverpb.Maintenance"

    /**
     * The method `etcdserverpb.Maintenance/Alarm`: Alarm activates, deactivates, and queries alarms regarding
     * cluster health.
     *
     * @since 1.0.0
     */
    public val ALARM: Rpc = Rpc(
        service = SERVICE,
        method = "Alarm",
        kind = RpcKind.UNARY,
        request = AlarmRequestMessage,
        response = AlarmResponseMessage,
    )

    /**
     * The method `etcdserverpb.Maintenance/Status`: Status gets the status of the member.
     *
     * @since 1.0.0
     */
    public val STATUS: Rpc = Rpc(
        service = SERVICE,
        method = "Status",
        kind = RpcKind.UNARY,
        request = StatusRequestMessage,
        response = StatusResponseMessage,
    )

    /**
     * The method `etcdserverpb.Maintenance/Defragment`: Defragment defragments a member's backend database to
     * recover storage space.
     *
     * @since 1.0.0
     */
    public val DEFRAGMENT: Rpc = Rpc(
        service = SERVICE,
        method = "Defragment",
        kind = RpcKind.UNARY,
        request = DefragmentRequestMessage,
        response = DefragmentResponseMessage,
    )

    /**
     * The method `etcdserverpb.Maintenance/Hash`: Hash computes the hash of whole backend keyspace, including key,
     * lease, and other buckets in storage. This is designed for testing ONLY! Do not rely on this in production
     * with ongoing transactions, since Hash operation does not hold MVCC locks. Use "HashKV" API instead for "key"
     * bucket consistency checks.
     *
     * @since 1.0.0
     */
    public val HASH: Rpc = Rpc(
        service = SERVICE,
        method = "Hash",
        kind = RpcKind.UNARY,
        request = HashRequestMessage,
        response = HashResponseMessage,
    )

    /**
     * The method `etcdserverpb.Maintenance/HashKV`: HashKV computes the hash of all MVCC keys up to a given
     * revision. It only iterates "key" bucket in backend storage.
     *
     * @since 1.0.0
     */
    public val HASH_KV: Rpc = Rpc(
        service = SERVICE,
        method = "HashKV",
        kind = RpcKind.UNARY,
        request = HashKVRequestMessage,
        response = HashKVResponseMessage,
    )

    /**
     * The method `etcdserverpb.Maintenance/Snapshot`: Snapshot sends a snapshot of the entire backend from a member
     * over a stream to a client.
     *
     * @since 1.0.0
     */
    public val SNAPSHOT: Rpc = Rpc(
        service = SERVICE,
        method = "Snapshot",
        kind = RpcKind.SERVER_STREAMING,
        request = SnapshotRequestMessage,
        response = SnapshotResponseMessage,
    )

    /**
     * The method `etcdserverpb.Maintenance/MoveLeader`: MoveLeader requests current leader node to transfer its
     * leadership to transferee.
     *
     * @since 1.0.0
     */
    public val MOVE_LEADER: Rpc = Rpc(
        service = SERVICE,
        method = "MoveLeader",
        kind = RpcKind.UNARY,
        request = MoveLeaderRequestMessage,
        response = MoveLeaderResponseMessage,
    )

    /**
     * The method `etcdserverpb.Maintenance/Downgrade`: Downgrade requests downgrades, verifies feasibility or
     * cancels downgrade on the cluster version. Supported since etcd 3.5.
     *
     * @since 1.0.0
     */
    public val DOWNGRADE: Rpc = Rpc(
        service = SERVICE,
        method = "Downgrade",
        kind = RpcKind.UNARY,
        request = DowngradeRequestMessage,
        response = DowngradeResponseMessage,
    )
}
