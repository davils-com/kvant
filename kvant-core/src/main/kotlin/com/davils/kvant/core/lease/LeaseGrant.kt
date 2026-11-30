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

package com.davils.kvant.core.lease

import kotlin.time.Duration

/**
 * A lease that etcd granted.
 *
 * A grant is immutable and safe to share between threads.
 *
 * @property id the ID of the lease.
 * @property ttl the time to live etcd chose, in whole seconds; it may be longer than the one asked for.
 * @since 1.0.0
 */
public class LeaseGrant internal constructor(
    public val id: Long,
    public val ttl: Duration,
) {
    /**
     * Compares every property.
     *
     * @param other the object to compare with.
     * @return `true` if [other] has the same properties.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is LeaseGrant &&
        other.id == id &&
        other.ttl == ttl

    /**
     * Combines every property.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        var result = id.hashCode()
        result = result * PRIME + ttl.hashCode()
        return result
    }

    /**
     * Shows the properties; bytes only by their size.
     *
     * @return the value as text.
     * @since 1.0.0
     */
    override fun toString(): String = "LeaseGrant(id=$id, ttl=$ttl)"

    private companion object {
        const val PRIME: Int = 31
    }
}
