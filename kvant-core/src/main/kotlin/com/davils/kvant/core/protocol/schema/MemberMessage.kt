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
 * The message `etcdserverpb.Member` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object MemberMessage : Schema("etcdserverpb.Member") {
    /**
     * The field `ID` (1) of `etcdserverpb.Member`: ID is the member ID for this member.
     *
     * @since 1.0.0
     */
    public val ID: Field = field(number = 1, name = "ID", kind = FieldKind.UINT64)

    /**
     * The field `name` (2) of `etcdserverpb.Member`: name is the human-readable name of the member. If the member
     * is not started, the name will be an empty string.
     *
     * @since 1.0.0
     */
    public val NAME: Field = field(number = 2, name = "name", kind = FieldKind.STRING)

    /**
     * The field `peerURLs` (3) of `etcdserverpb.Member`: peerURLs is the list of URLs the member exposes to the
     * cluster for communication.
     *
     * @since 1.0.0
     */
    public val PEER_URLS: Field = field(number = 3, name = "peerURLs", kind = FieldKind.STRING, isRepeated = true)

    /**
     * The field `clientURLs` (4) of `etcdserverpb.Member`: clientURLs is the list of URLs the member exposes to
     * clients for communication. If the member is not started, clientURLs will be empty.
     *
     * @since 1.0.0
     */
    public val CLIENT_URLS: Field = field(number = 4, name = "clientURLs", kind = FieldKind.STRING, isRepeated = true)

    /**
     * The field `isLearner` (5) of `etcdserverpb.Member`: isLearner indicates if the member is raft learner.
     *
     * @since 1.0.0
     */
    public val IS_LEARNER: Field = field(number = 5, name = "isLearner", kind = FieldKind.BOOL)
}
