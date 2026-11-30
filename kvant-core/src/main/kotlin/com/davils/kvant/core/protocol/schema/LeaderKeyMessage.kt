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
 * The message `v3electionpb.LeaderKey` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 server/etcdserver/api/v3election/v3electionpb/v3election.proto",
)
public object LeaderKeyMessage : Schema("v3electionpb.LeaderKey") {
    /**
     * The field `name` (1) of `v3electionpb.LeaderKey`: name is the election identifier that corresponds to the
     * leadership key.
     *
     * @since 1.0.0
     */
    public val NAME: Field = field(number = 1, name = "name", kind = FieldKind.BYTES)

    /**
     * The field `key` (2) of `v3electionpb.LeaderKey`: key is an opaque key representing the ownership of the
     * election. If the key is deleted, then leadership is lost.
     *
     * @since 1.0.0
     */
    public val KEY: Field = field(number = 2, name = "key", kind = FieldKind.BYTES)

    /**
     * The field `rev` (3) of `v3electionpb.LeaderKey`: rev is the creation revision of the key. It can be used to
     * test for ownership of an election during transactions by testing the key's creation revision matches rev.
     *
     * @since 1.0.0
     */
    public val REV: Field = field(number = 3, name = "rev", kind = FieldKind.INT64)

    /**
     * The field `lease` (4) of `v3electionpb.LeaderKey`: lease is the lease ID of the election leader.
     *
     * @since 1.0.0
     */
    public val LEASE: Field = field(number = 4, name = "lease", kind = FieldKind.INT64)
}
