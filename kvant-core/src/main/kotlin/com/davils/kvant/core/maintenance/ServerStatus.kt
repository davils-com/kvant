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
 * @property storageVersion the version of the storage format; empty for etcd before 3.6.
 * @property database the space the database takes.
 * @property raft how far the raft log has come.
 * @property leader the ID of the leader the member knows, or 0 for none.
 * @property isLearner whether the member is a learner.
 * @since 1.0.0
 */
public class ServerStatus internal constructor(
    public val header: ResponseHeader,
    public val version: String,
    public val storageVersion: String,
    public val database: DatabaseUsage,
    public val raft: RaftProgress,
    public val leader: Long,
    errorsValues: List<String>,
    public val isLearner: Boolean,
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
        other.storageVersion == storageVersion &&
        other.database == database &&
        other.raft == raft &&
        other.leader == leader &&
        other.errors == errors &&
        other.isLearner == isLearner

    /**
     * Combines every property.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        var result = header.hashCode()
        result = result * PRIME + version.hashCode()
        result = result * PRIME + storageVersion.hashCode()
        result = result * PRIME + database.hashCode()
        result = result * PRIME + raft.hashCode()
        result = result * PRIME + leader.hashCode()
        result = result * PRIME + errors.hashCode()
        result = result * PRIME + isLearner.hashCode()
        return result
    }

    /**
     * Shows the properties; bytes only by their size.
     *
     * @return the value as text.
     * @since 1.0.0
     */
    override fun toString(): String = "ServerStatus(header=$header, version=${SafeText.text(version)}, " +
        "storageVersion=${SafeText.text(storageVersion)}, database=$database, raft=$raft, leader=$leader, " +
        "errors=${errors.map { item -> SafeText.text(item) }}, isLearner=$isLearner)"

    private companion object {
        const val PRIME: Int = 31
    }
}
