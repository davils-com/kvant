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
 * The message `etcdserverpb.DowngradeRequest` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object DowngradeRequestMessage : Schema("etcdserverpb.DowngradeRequest") {
    /**
     * The field `action` (1) of `etcdserverpb.DowngradeRequest`: action is the kind of downgrade request to issue.
     * The action may VALIDATE the target version, DOWNGRADE the cluster version, or CANCEL the current downgrading
     * job.
     *
     * @since 1.0.0
     */
    public val ACTION: Field = field(number = 1, name = "action", kind = FieldKind.ENUM)

    /**
     * The field `version` (2) of `etcdserverpb.DowngradeRequest`: version is the target version to downgrade.
     *
     * @since 1.0.0
     */
    public val VERSION: Field = field(number = 2, name = "version", kind = FieldKind.STRING)

    /**
     * The values of the enum `etcdserverpb.DowngradeRequest.DowngradeAction`.
     *
     * @since 1.0.0
     */
    public object DowngradeAction {
        /**
         * The value `VALIDATE` (0).
         *
         * @since 1.0.0
         */
        public const val VALIDATE: Long = 0L

        /**
         * The value `ENABLE` (1).
         *
         * @since 1.0.0
         */
        public const val ENABLE: Long = 1L

        /**
         * The value `CANCEL` (2).
         *
         * @since 1.0.0
         */
        public const val CANCEL: Long = 2L
    }
}
