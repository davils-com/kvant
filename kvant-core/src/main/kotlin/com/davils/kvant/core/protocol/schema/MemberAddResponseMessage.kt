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
 * The message `etcdserverpb.MemberAddResponse` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object MemberAddResponseMessage : Schema("etcdserverpb.MemberAddResponse") {
    /**
     * The field `header` (1) of `etcdserverpb.MemberAddResponse`.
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
     * The field `member` (2) of `etcdserverpb.MemberAddResponse`: member is the member information for the added
     * member.
     *
     * @since 1.0.0
     */
    public val MEMBER: Field = field(number = 2, name = "member", kind = FieldKind.MESSAGE, target = { MemberMessage })

    /**
     * The field `members` (3) of `etcdserverpb.MemberAddResponse`: members is a list of all members after adding
     * the new member.
     *
     * @since 1.0.0
     */
    public val MEMBERS: Field = field(
        number = 3,
        name = "members",
        kind = FieldKind.MESSAGE,
        isRepeated = true,
        target = { MemberMessage },
    )
}
