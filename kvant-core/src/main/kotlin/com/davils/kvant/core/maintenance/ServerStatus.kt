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

package com.davils.kvant.core.maintenance

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList
import com.davils.kore.core.text.SafeText
import com.davils.kvant.core.kv.ResponseHeader

/**
 * The state of one member.
 *
 * A status is immutable and safe to share between threads.
 *
 * @property header the header of the answer, naming the member.
 * @property version the version of etcd the member runs, such as `3.6.17`.
 * @property dbSize the size of the database file, in bytes.
 * @property dbSizeInUse the bytes of the database in use, which defragmentation can reach.
 * @property dbSizeQuota the quota of the database, in bytes; 0 for etcd before 3.6.
 * @property leader the ID of the leader the member knows, or 0 for none.
 * @property raftIndex the raft index of the member.
 * @property raftTerm the raft term of the member.
 * @property raftAppliedIndex the raft index the member applied.
 * @property isLearner whether the member is a learner.
 * @property storageVersion the version of the storage format; empty for etcd before 3.6.
 * @since 1.0.0
 */
public class ServerStatus internal constructor(
    public val header: ResponseHeader,
    public val version: String,
    public val dbSize: Long,
    public val dbSizeInUse: Long,
    public val dbSizeQuota: Long,
    public val leader: Long,
    public val raftIndex: Long,
    public val raftTerm: Long,
    public val raftAppliedIndex: Long,
    errorsValues: List<String>,
    public val isLearner: Boolean,
    public val storageVersion: String,
) {
    /**
     * The errors the member reports, such as a raised alarm.
     *
     * @since 1.0.0
     */
    public val errors: List<String> = errorsValues.immutableList()

    /**
     * Whether the member knows a leader.
     *
     * @since 1.0.0
     */
    public val hasLeader: Boolean get() = leader != 0L

    /**
     * Compares every property.
     *
     * @param other the object to compare with.
     * @return `true` if [other] has the same properties.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is ServerStatus &&
        other.header == header &&
        other.version == version &&
        other.dbSize == dbSize &&
        other.dbSizeInUse == dbSizeInUse &&
        other.dbSizeQuota == dbSizeQuota &&
        other.leader == leader &&
        other.raftIndex == raftIndex &&
        other.raftTerm == raftTerm &&
        other.raftAppliedIndex == raftAppliedIndex &&
        other.errors == errors &&
        other.isLearner == isLearner &&
        other.storageVersion == storageVersion

    /**
     * Combines every property.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        var result = header.hashCode()
        result = result * PRIME + version.hashCode()
        result = result * PRIME + dbSize.hashCode()
        result = result * PRIME + dbSizeInUse.hashCode()
        result = result * PRIME + dbSizeQuota.hashCode()
        result = result * PRIME + leader.hashCode()
        result = result * PRIME + raftIndex.hashCode()
        result = result * PRIME + raftTerm.hashCode()
        result = result * PRIME + raftAppliedIndex.hashCode()
        result = result * PRIME + errors.hashCode()
        result = result * PRIME + isLearner.hashCode()
        result = result * PRIME + storageVersion.hashCode()
        return result
    }

    /**
     * Shows the properties; bytes only by their size.
     *
     * @return the value as text.
     * @since 1.0.0
     */
    override fun toString(): String =
        "ServerStatus(header=$header, version=${SafeText.text(version)}, dbSize=$dbSize, " +
            "dbSizeInUse=$dbSizeInUse, dbSizeQuota=$dbSizeQuota, leader=$leader, raftIndex=$raftIndex, " +
            "raftTerm=$raftTerm, raftAppliedIndex=$raftAppliedIndex, " +
            "errors=${errors.map { item -> SafeText.text(item) }}, isLearner=$isLearner, " +
            "storageVersion=${SafeText.text(storageVersion)})"

    private companion object {
        const val PRIME: Int = 31
    }
}
