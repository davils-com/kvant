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

package com.davils.kvant.core.cluster

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList

/**
 * The answer to adding a member.
 *
 * A result is immutable and safe to share between threads.
 *
 * @property member the member that was added; it starts without a name and client URLs.
 * @since 1.0.0
 */
public class MemberAddResult internal constructor(
    public val member: Member,
    membersValues: List<Member>,
) {
    /**
     * Every member of the cluster after the change.
     *
     * @since 1.0.0
     */
    public val members: List<Member> = membersValues.immutableList()

    /**
     * Compares every property.
     *
     * @param other the object to compare with.
     * @return `true` if [other] has the same properties.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is MemberAddResult &&
        other.member == member &&
        other.members == members

    /**
     * Combines every property.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        var result = member.hashCode()
        result = result * PRIME + members.hashCode()
        return result
    }

    /**
     * Shows the properties; bytes only by their size.
     *
     * @return the value as text.
     * @since 1.0.0
     */
    override fun toString(): String = "MemberAddResult(member=$member, members=<${members.size} items>)"

    private companion object {
        const val PRIME: Int = 31
    }
}
