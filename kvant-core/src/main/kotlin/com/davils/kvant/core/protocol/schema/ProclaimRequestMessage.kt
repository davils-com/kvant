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
 * The message `v3electionpb.ProclaimRequest` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 server/etcdserver/api/v3election/v3electionpb/v3election.proto",
)
public object ProclaimRequestMessage : Schema("v3electionpb.ProclaimRequest") {
    /**
     * The field `leader` (1) of `v3electionpb.ProclaimRequest`: leader is the leadership hold on the election.
     *
     * @since 1.0.0
     */
    public val LEADER: Field = field(
        number = 1,
        name = "leader",
        kind = FieldKind.MESSAGE,
        target = { LeaderKeyMessage },
    )

    /**
     * The field `value` (2) of `v3electionpb.ProclaimRequest`: value is an update meant to overwrite the leader's
     * current value.
     *
     * @since 1.0.0
     */
    public val VALUE: Field = field(number = 2, name = "value", kind = FieldKind.BYTES)
}
