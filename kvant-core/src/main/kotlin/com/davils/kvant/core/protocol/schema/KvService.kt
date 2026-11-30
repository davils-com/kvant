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
 * The methods of the gRPC service `etcdserverpb.KV` of etcd.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object KvService {
    private const val SERVICE: String = "etcdserverpb.KV"

    /**
     * The method `etcdserverpb.KV/Range`: Range gets the keys in the range from the key-value store.
     *
     * @since 1.0.0
     */
    public val RANGE: Rpc = Rpc(
        service = SERVICE,
        method = "Range",
        kind = RpcKind.UNARY,
        request = RangeRequestMessage,
        response = RangeResponseMessage,
    )

    /**
     * The method `etcdserverpb.KV/RangeStream`: RangeStream gets the keys in the range from the key-value store.
     * This RPC is intentionally gRPC-only and does not provide a grpc-gateway REST mapping, because streaming
     * chunked responses are not a good fit for standard JSON/REST semantics.
     *
     * @since 1.0.0
     */
    public val RANGE_STREAM: Rpc = Rpc(
        service = SERVICE,
        method = "RangeStream",
        kind = RpcKind.SERVER_STREAMING,
        request = RangeRequestMessage,
        response = RangeStreamResponseMessage,
    )

    /**
     * The method `etcdserverpb.KV/Put`: Put puts the given key into the key-value store. A put request increments
     * the revision of the key-value store and generates one event in the event history.
     *
     * @since 1.0.0
     */
    public val PUT: Rpc = Rpc(
        service = SERVICE,
        method = "Put",
        kind = RpcKind.UNARY,
        request = PutRequestMessage,
        response = PutResponseMessage,
    )

    /**
     * The method `etcdserverpb.KV/DeleteRange`: DeleteRange deletes the given range from the key-value store. A
     * delete request increments the revision of the key-value store and generates a delete event in the event
     * history for every deleted key.
     *
     * @since 1.0.0
     */
    public val DELETE_RANGE: Rpc = Rpc(
        service = SERVICE,
        method = "DeleteRange",
        kind = RpcKind.UNARY,
        request = DeleteRangeRequestMessage,
        response = DeleteRangeResponseMessage,
    )

    /**
     * The method `etcdserverpb.KV/Txn`: Txn processes multiple requests in a single transaction. A txn request
     * increments the revision of the key-value store and generates events with the same revision for every
     * completed request. It is not allowed to modify the same key several times within one txn.
     *
     * @since 1.0.0
     */
    public val TXN: Rpc = Rpc(
        service = SERVICE,
        method = "Txn",
        kind = RpcKind.UNARY,
        request = TxnRequestMessage,
        response = TxnResponseMessage,
    )

    /**
     * The method `etcdserverpb.KV/Compact`: Compact compacts the event history in the etcd key-value store. The
     * key-value store should be periodically compacted or the event history will continue to grow indefinitely.
     *
     * @since 1.0.0
     */
    public val COMPACT: Rpc = Rpc(
        service = SERVICE,
        method = "Compact",
        kind = RpcKind.UNARY,
        request = CompactionRequestMessage,
        response = CompactionResponseMessage,
    )
}
