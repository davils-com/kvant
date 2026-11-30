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
 * The message `etcdserverpb.SnapshotResponse` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object SnapshotResponseMessage : Schema("etcdserverpb.SnapshotResponse") {
    /**
     * The field `header` (1) of `etcdserverpb.SnapshotResponse`: header has the current key-value store
     * information. The first header in the snapshot stream indicates the point in time of the snapshot.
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
     * The field `remaining_bytes` (2) of `etcdserverpb.SnapshotResponse`: remaining_bytes is the number of blob
     * bytes to be sent after this message.
     *
     * @since 1.0.0
     */
    public val REMAINING_BYTES: Field = field(number = 2, name = "remaining_bytes", kind = FieldKind.UINT64)

    /**
     * The field `blob` (3) of `etcdserverpb.SnapshotResponse`: blob contains the next chunk of the snapshot in the
     * snapshot stream.
     *
     * @since 1.0.0
     */
    public val BLOB: Field = field(number = 3, name = "blob", kind = FieldKind.BYTES)

    /**
     * The field `version` (4) of `etcdserverpb.SnapshotResponse`: local version of server that created the
     * snapshot. In cluster with binaries with different version, each cluster can return different result. Informs
     * which etcd server version should be used when restoring the snapshot.
     *
     * @since 1.0.0
     */
    public val VERSION: Field = field(number = 4, name = "version", kind = FieldKind.STRING)
}
