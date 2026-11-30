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
 * How much space the database of a member takes.
 *
 * A value is immutable and safe to share between threads.
 *
 * @property size the size of the database file, in bytes.
 * @property inUse the bytes of the database in use; defragmentation can shrink the file to it.
 * @property quota the quota of the database, in bytes; 0 for etcd before 3.6.
 * @since 1.0.0
 */
public class DatabaseUsage internal constructor(
    public val size: Long,
    public val inUse: Long,
    public val quota: Long,
) {
    /**
     * Compares every property.
     *
     * @param other the object to compare with.
     * @return `true` if [other] has the same properties.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is DatabaseUsage &&
        other.size == size &&
        other.inUse == inUse &&
        other.quota == quota

    /**
     * Combines every property.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        var result = size.hashCode()
        result = result * PRIME + inUse.hashCode()
        result = result * PRIME + quota.hashCode()
        return result
    }

    /**
     * Shows the properties; bytes only by their size.
     *
     * @return the value as text.
     * @since 1.0.0
     */
    override fun toString(): String = "DatabaseUsage(size=$size, inUse=$inUse, quota=$quota)"

    private companion object {
        const val PRIME: Int = 31
    }
}
