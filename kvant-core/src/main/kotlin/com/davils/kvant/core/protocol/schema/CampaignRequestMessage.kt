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
 * The message `v3electionpb.CampaignRequest` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 server/etcdserver/api/v3election/v3electionpb/v3election.proto",
)
public object CampaignRequestMessage : Schema("v3electionpb.CampaignRequest") {
    /**
     * The field `name` (1) of `v3electionpb.CampaignRequest`: name is the election's identifier for the campaign.
     *
     * @since 1.0.0
     */
    public val NAME: Field = field(number = 1, name = "name", kind = FieldKind.BYTES)

    /**
     * The field `lease` (2) of `v3electionpb.CampaignRequest`: lease is the ID of the lease attached to leadership
     * of the election. If the lease expires or is revoked before resigning leadership, then the leadership is
     * transferred to the next campaigner, if any.
     *
     * @since 1.0.0
     */
    public val LEASE: Field = field(number = 2, name = "lease", kind = FieldKind.INT64)

    /**
     * The field `value` (3) of `v3electionpb.CampaignRequest`: value is the initial proclaimed value set when the
     * campaigner wins the election.
     *
     * @since 1.0.0
     */
    public val VALUE: Field = field(number = 3, name = "value", kind = FieldKind.BYTES)
}
