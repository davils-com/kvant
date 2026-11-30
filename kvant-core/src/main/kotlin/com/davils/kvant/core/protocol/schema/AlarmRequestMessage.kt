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
 * The message `etcdserverpb.AlarmRequest` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object AlarmRequestMessage : Schema("etcdserverpb.AlarmRequest") {
    /**
     * The field `action` (1) of `etcdserverpb.AlarmRequest`: action is the kind of alarm request to issue. The
     * action may GET alarm statuses, ACTIVATE an alarm, or DEACTIVATE a raised alarm.
     *
     * @since 1.0.0
     */
    public val ACTION: Field = field(number = 1, name = "action", kind = FieldKind.ENUM)

    /**
     * The field `memberID` (2) of `etcdserverpb.AlarmRequest`: memberID is the ID of the member associated with the
     * alarm. If memberID is 0, the alarm request covers all members.
     *
     * @since 1.0.0
     */
    public val MEMBER_ID: Field = field(number = 2, name = "memberID", kind = FieldKind.UINT64)

    /**
     * The field `alarm` (3) of `etcdserverpb.AlarmRequest`: alarm is the type of alarm to consider for this
     * request.
     *
     * @since 1.0.0
     */
    public val ALARM: Field = field(number = 3, name = "alarm", kind = FieldKind.ENUM)

    /**
     * The values of the enum `etcdserverpb.AlarmRequest.AlarmAction`.
     *
     * @since 1.0.0
     */
    public object AlarmAction {
        /**
         * The value `GET` (0).
         *
         * @since 1.0.0
         */
        public const val GET: Long = 0L

        /**
         * The value `ACTIVATE` (1).
         *
         * @since 1.0.0
         */
        public const val ACTIVATE: Long = 1L

        /**
         * The value `DEACTIVATE` (2).
         *
         * @since 1.0.0
         */
        public const val DEACTIVATE: Long = 2L
    }
}
