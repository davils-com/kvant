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
 * The message `etcdserverpb.StatusResponse` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object StatusResponseMessage : Schema("etcdserverpb.StatusResponse") {
    /**
     * The field `header` (1) of `etcdserverpb.StatusResponse`.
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
     * The field `version` (2) of `etcdserverpb.StatusResponse`: version is the cluster protocol version used by the
     * responding member.
     *
     * @since 1.0.0
     */
    public val VERSION: Field = field(number = 2, name = "version", kind = FieldKind.STRING)

    /**
     * The field `dbSize` (3) of `etcdserverpb.StatusResponse`: dbSize is the size of the backend database
     * physically allocated, in bytes, of the responding member.
     *
     * @since 1.0.0
     */
    public val DB_SIZE: Field = field(number = 3, name = "dbSize", kind = FieldKind.INT64)

    /**
     * The field `leader` (4) of `etcdserverpb.StatusResponse`: leader is the member ID which the responding member
     * believes is the current leader.
     *
     * @since 1.0.0
     */
    public val LEADER: Field = field(number = 4, name = "leader", kind = FieldKind.UINT64)

    /**
     * The field `raftIndex` (5) of `etcdserverpb.StatusResponse`: raftIndex is the current raft committed index of
     * the responding member.
     *
     * @since 1.0.0
     */
    public val RAFT_INDEX: Field = field(number = 5, name = "raftIndex", kind = FieldKind.UINT64)

    /**
     * The field `raftTerm` (6) of `etcdserverpb.StatusResponse`: raftTerm is the current raft term of the
     * responding member.
     *
     * @since 1.0.0
     */
    public val RAFT_TERM: Field = field(number = 6, name = "raftTerm", kind = FieldKind.UINT64)

    /**
     * The field `raftAppliedIndex` (7) of `etcdserverpb.StatusResponse`: raftAppliedIndex is the current raft
     * applied index of the responding member.
     *
     * @since 1.0.0
     */
    public val RAFT_APPLIED_INDEX: Field = field(number = 7, name = "raftAppliedIndex", kind = FieldKind.UINT64)

    /**
     * The field `errors` (8) of `etcdserverpb.StatusResponse`: errors contains alarm/health information and status.
     *
     * @since 1.0.0
     */
    public val ERRORS: Field = field(number = 8, name = "errors", kind = FieldKind.STRING, isRepeated = true)

    /**
     * The field `dbSizeInUse` (9) of `etcdserverpb.StatusResponse`: dbSizeInUse is the size of the backend database
     * logically in use, in bytes, of the responding member.
     *
     * @since 1.0.0
     */
    public val DB_SIZE_IN_USE: Field = field(number = 9, name = "dbSizeInUse", kind = FieldKind.INT64)

    /**
     * The field `isLearner` (10) of `etcdserverpb.StatusResponse`: isLearner indicates if the member is raft
     * learner.
     *
     * @since 1.0.0
     */
    public val IS_LEARNER: Field = field(number = 10, name = "isLearner", kind = FieldKind.BOOL)

    /**
     * The field `storageVersion` (11) of `etcdserverpb.StatusResponse`: storageVersion is the version of the db
     * file. It might be updated with delay in relationship to the target cluster version.
     *
     * @since 1.0.0
     */
    public val STORAGE_VERSION: Field = field(number = 11, name = "storageVersion", kind = FieldKind.STRING)

    /**
     * The field `dbSizeQuota` (12) of `etcdserverpb.StatusResponse`: dbSizeQuota is the configured etcd storage
     * quota in bytes (the value passed to etcd instance by flag --quota-backend-bytes).
     *
     * @since 1.0.0
     */
    public val DB_SIZE_QUOTA: Field = field(number = 12, name = "dbSizeQuota", kind = FieldKind.INT64)

    /**
     * The field `downgradeInfo` (13) of `etcdserverpb.StatusResponse`: downgradeInfo indicates if there is
     * downgrade process.
     *
     * @since 1.0.0
     */
    public val DOWNGRADE_INFO: Field = field(
        number = 13,
        name = "downgradeInfo",
        kind = FieldKind.MESSAGE,
        target = { DowngradeInfoMessage },
    )
}
