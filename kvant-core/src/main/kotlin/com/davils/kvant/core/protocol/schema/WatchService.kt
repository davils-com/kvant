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
 * The methods of the gRPC service `etcdserverpb.Watch` of etcd.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object WatchService {
    private const val SERVICE: String = "etcdserverpb.Watch"

    /**
     * The method `etcdserverpb.Watch/Watch`: Watch watches for events happening or that have happened. Both input
     * and output are streams; the input stream is for creating and canceling watchers and the output stream sends
     * events. One watch RPC can watch on multiple key ranges, streaming events for several watches at once. The
     * entire event history can be watched starting from the last compaction revision.
     *
     * @since 1.0.0
     */
    public val WATCH: Rpc = Rpc(
        service = SERVICE,
        method = "Watch",
        kind = RpcKind.BIDI_STREAMING,
        request = WatchRequestMessage,
        response = WatchResponseMessage,
    )
}
