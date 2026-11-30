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

package com.davils.kvant.core.maintenance

import com.davils.kvant.core.kv.ResponseHeader

/**
 * The hash of the key-value store of one member up to a revision, used to compare the members.
 *
 * A result is immutable and safe to share between threads.
 *
 * @property header the header of the answer.
 * @property hash the hash, an unsigned 32-bit number.
 * @property compactRevision the compact revision the hash starts at.
 * @property hashRevision the revision the hash ends at; 0 for etcd before 3.6.
 * @since 1.0.0
 */
public class HashKvResult internal constructor(
    public val header: ResponseHeader,
    public val hash: Long,
    public val compactRevision: Long,
    public val hashRevision: Long,
) {
    /**
     * Compares every property.
     *
     * @param other the object to compare with.
     * @return `true` if [other] has the same properties.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is HashKvResult &&
        other.header == header &&
        other.hash == hash &&
        other.compactRevision == compactRevision &&
        other.hashRevision == hashRevision

    /**
     * Combines every property.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        var result = header.hashCode()
        result = result * PRIME + hash.hashCode()
        result = result * PRIME + compactRevision.hashCode()
        result = result * PRIME + hashRevision.hashCode()
        return result
    }

    /**
     * Shows the properties; bytes only by their size.
     *
     * @return the value as text.
     * @since 1.0.0
     */
    override fun toString(): String =
        "HashKvResult(header=$header, hash=$hash, compactRevision=$compactRevision, hashRevision=$hashRevision)"

    private companion object {
        const val PRIME: Int = 31
    }
}
