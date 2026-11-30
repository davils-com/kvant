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
 * The message `etcdserverpb.RangeStreamResponse` of the etcd API.
 *
 * RangeStreamResponse is the response for the RangeStream RPC.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object RangeStreamResponseMessage : Schema("etcdserverpb.RangeStreamResponse") {
    /**
     * The field `range_response` (1) of `etcdserverpb.RangeStreamResponse`: range_response is a partial response
     * for the KV.RangeStream RPC. The result of proto.Merge() applied on all responses should result in the same
     * RangeResponse response as to the Range() method. Field population across chunks: - kvs: each chunk carries a
     * disjoint slice of the result. Concatenating them in order yields the full key set. - header, more, count: set
     * only on the final chunk. Non-merge clients can rely on io.EOF (end of stream) to detect completion. These
     * fields are provided for clients that merge all responses into a single RangeResponse.
     *
     * @since 1.0.0
     */
    public val RANGE_RESPONSE: Field = field(
        number = 1,
        name = "range_response",
        kind = FieldKind.MESSAGE,
        target = { RangeResponseMessage },
    )
}
