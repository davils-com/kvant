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
 * The message `etcdserverpb.AlarmMember` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object AlarmMemberMessage : Schema("etcdserverpb.AlarmMember") {
    /**
     * The field `memberID` (1) of `etcdserverpb.AlarmMember`: memberID is the ID of the member associated with the
     * raised alarm.
     *
     * @since 1.0.0
     */
    public val MEMBER_ID: Field = field(number = 1, name = "memberID", kind = FieldKind.UINT64)

    /**
     * The field `alarm` (2) of `etcdserverpb.AlarmMember`: alarm is the type of alarm which has been raised.
     *
     * @since 1.0.0
     */
    public val ALARM: Field = field(number = 2, name = "alarm", kind = FieldKind.ENUM)
}
