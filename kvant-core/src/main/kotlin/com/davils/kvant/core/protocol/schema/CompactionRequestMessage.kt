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
 * The message `etcdserverpb.CompactionRequest` of the etcd API.
 *
 * CompactionRequest compacts the key-value store up to a given revision. All superseded keys with a revision less
 * than the compaction revision will be removed.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object CompactionRequestMessage : Schema("etcdserverpb.CompactionRequest") {
    /**
     * The field `revision` (1) of `etcdserverpb.CompactionRequest`: revision is the key-value store revision for
     * the compaction operation.
     *
     * @since 1.0.0
     */
    public val REVISION: Field = field(number = 1, name = "revision", kind = FieldKind.INT64)

    /**
     * The field `physical` (2) of `etcdserverpb.CompactionRequest`: physical is set so the RPC will wait until the
     * compaction is physically applied to the local database such that compacted entries are totally removed from
     * the backend database.
     *
     * @since 1.0.0
     */
    public val PHYSICAL: Field = field(number = 2, name = "physical", kind = FieldKind.BOOL)
}
