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
 * The message `etcdserverpb.HashKVResponse` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object HashKVResponseMessage : Schema("etcdserverpb.HashKVResponse") {
    /**
     * The field `header` (1) of `etcdserverpb.HashKVResponse`.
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
     * The field `hash` (2) of `etcdserverpb.HashKVResponse`: hash is the hash value computed from the responding
     * member's MVCC keys up to a given revision.
     *
     * @since 1.0.0
     */
    public val HASH: Field = field(number = 2, name = "hash", kind = FieldKind.UINT32)

    /**
     * The field `compact_revision` (3) of `etcdserverpb.HashKVResponse`: compact_revision is the compacted revision
     * of key-value store when hash begins.
     *
     * @since 1.0.0
     */
    public val COMPACT_REVISION: Field = field(number = 3, name = "compact_revision", kind = FieldKind.INT64)

    /**
     * The field `hash_revision` (4) of `etcdserverpb.HashKVResponse`: hash_revision is the revision up to which the
     * hash is calculated.
     *
     * @since 1.0.0
     */
    public val HASH_REVISION: Field = field(number = 4, name = "hash_revision", kind = FieldKind.INT64)
}
