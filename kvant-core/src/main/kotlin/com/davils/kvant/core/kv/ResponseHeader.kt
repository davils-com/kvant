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

package com.davils.kvant.core.kv

/**
 * The header of every response of etcd: which cluster and member answered and the revision of the store when it
 * did.
 *
 * A header is immutable and safe to share between threads.
 *
 * @property clusterId the ID of the cluster, an unsigned 64-bit number held in a [Long].
 * @property memberId the ID of the member that answered, an unsigned 64-bit number held in a [Long].
 * @property revision the revision of the key-value store when the request was served.
 * @property raftTerm the raft term of the member when the request was served.
 * @since 1.0.0
 */
public class ResponseHeader internal constructor(
    public val clusterId: Long,
    public val memberId: Long,
    public val revision: Long,
    public val raftTerm: Long,
) {
    /**
     * Compares every property.
     *
     * @param other the object to compare with.
     * @return `true` if [other] has the same properties.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is ResponseHeader &&
        other.clusterId == clusterId &&
        other.memberId == memberId &&
        other.revision == revision &&
        other.raftTerm == raftTerm

    /**
     * Combines every property.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        var result = clusterId.hashCode()
        result = result * PRIME + memberId.hashCode()
        result = result * PRIME + revision.hashCode()
        result = result * PRIME + raftTerm.hashCode()
        return result
    }

    /**
     * Shows the properties; bytes only by their size.
     *
     * @return the value as text.
     * @since 1.0.0
     */
    override fun toString(): String =
        "ResponseHeader(clusterId=$clusterId, memberId=$memberId, revision=$revision, raftTerm=$raftTerm)"

    private companion object {
        const val PRIME: Int = 31
    }
}
