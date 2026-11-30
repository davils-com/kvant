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
import com.davils.kore.core.text.SafeText

/**
 * One member of the cluster.
 *
 * A member is immutable and safe to share between threads.
 *
 * @property id the ID of the member, an unsigned 64-bit number held in a [Long].
 * @property name the name of the member; empty while a member that was added has not started.
 * @property isLearner whether the member is a learner, which does not vote and cannot serve most requests.
 * @since 1.0.0
 */
public class Member internal constructor(
    public val id: Long,
    public val name: String,
    peerUrlsValues: List<String>,
    clientUrlsValues: List<String>,
    public val isLearner: Boolean,
) {
    /**
     * The URLs the other members reach this member at.
     *
     * @since 1.0.0
     */
    public val peerUrls: List<String> = peerUrlsValues.immutableList()

    /**
     * The URLs clients reach this member at; empty while it has not started.
     *
     * @since 1.0.0
     */
    public val clientUrls: List<String> = clientUrlsValues.immutableList()

    /**
     * Whether the member has started and published its name.
     *
     * @since 1.0.0
     */
    public val isStarted: Boolean get() = name.isNotEmpty()

    /**
     * Compares every property.
     *
     * @param other the object to compare with.
     * @return `true` if [other] has the same properties.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is Member &&
        other.id == id &&
        other.name == name &&
        other.peerUrls == peerUrls &&
        other.clientUrls == clientUrls &&
        other.isLearner == isLearner

    /**
     * Combines every property.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        var result = id.hashCode()
        result = result * PRIME + name.hashCode()
        result = result * PRIME + peerUrls.hashCode()
        result = result * PRIME + clientUrls.hashCode()
        result = result * PRIME + isLearner.hashCode()
        return result
    }

    /**
     * Shows the properties; bytes only by their size.
     *
     * @return the value as text.
     * @since 1.0.0
     */
    override fun toString(): String = "Member(id=$id, name=${SafeText.text(name)}, " +
        "peerUrls=${peerUrls.map { item -> SafeText.text(item) }}, " +
        "clientUrls=${clientUrls.map { item -> SafeText.text(item) }}, isLearner=$isLearner)"

    private companion object {
        const val PRIME: Int = 31
    }
}
