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

package com.davils.kvant.core.lease

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList
import kotlinx.io.bytestring.ByteString
import kotlin.time.Duration

/**
 * How long a lease still lives.
 *
 * A value is immutable and safe to share between threads.
 *
 * @property id the ID of the lease.
 * @property remaining how long the lease still lives, in whole seconds; negative when it expired or never existed.
 * @property granted the time to live the lease was granted with.
 * @since 1.0.0
 */
public class LeaseTimeToLive internal constructor(
    public val id: Long,
    public val remaining: Duration,
    public val granted: Duration,
    keysValues: List<ByteString>,
) {
    /**
     * The keys attached to the lease, when they were asked for.
     *
     * @since 1.0.0
     */
    public val keys: List<ByteString> = keysValues.immutableList()

    /**
     * Whether the lease expired or never existed.
     *
     * @since 1.0.0
     */
    public val isExpired: Boolean get() = remaining.isNegative()

    /**
     * Compares every property.
     *
     * @param other the object to compare with.
     * @return `true` if [other] has the same properties.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is LeaseTimeToLive &&
        other.id == id &&
        other.remaining == remaining &&
        other.granted == granted &&
        other.keys == keys

    /**
     * Combines every property.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        var result = id.hashCode()
        result = result * PRIME + remaining.hashCode()
        result = result * PRIME + granted.hashCode()
        result = result * PRIME + keys.hashCode()
        return result
    }

    /**
     * Shows the properties; bytes only by their size.
     *
     * @return the value as text.
     * @since 1.0.0
     */
    override fun toString(): String =
        "LeaseTimeToLive(id=$id, remaining=$remaining, granted=$granted, keys=<${keys.size} items>)"

    private companion object {
        const val PRIME: Int = 31
    }
}
