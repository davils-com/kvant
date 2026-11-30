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

/**
 * How far the raft log of a member has come.
 *
 * A value is immutable and safe to share between threads.
 *
 * @property index the raft index of the member.
 * @property term the raft term of the member.
 * @property appliedIndex the raft index the member applied.
 * @since 1.0.0
 */
public class RaftProgress internal constructor(
    public val index: Long,
    public val term: Long,
    public val appliedIndex: Long,
) {
    /**
     * Compares every property.
     *
     * @param other the object to compare with.
     * @return `true` if [other] has the same properties.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is RaftProgress &&
        other.index == index &&
        other.term == term &&
        other.appliedIndex == appliedIndex

    /**
     * Combines every property.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        var result = index.hashCode()
        result = result * PRIME + term.hashCode()
        result = result * PRIME + appliedIndex.hashCode()
        return result
    }

    /**
     * Shows the properties; bytes only by their size.
     *
     * @return the value as text.
     * @since 1.0.0
     */
    override fun toString(): String = "RaftProgress(index=$index, term=$term, appliedIndex=$appliedIndex)"

    private companion object {
        const val PRIME: Int = 31
    }
}
