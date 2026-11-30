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

package com.davils.kvant.core.kv

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList

/**
 * The answer to a deletion of a key or a range.
 *
 * A result is immutable and safe to share between threads.
 *
 * @property header the header of the answer.
 * @property deleted how many keys were deleted.
 * @since 1.0.0
 */
public class DeleteResult internal constructor(
    public val header: ResponseHeader,
    public val deleted: Long,
    previousValues: List<KeyValue>,
) {
    /**
     * The deleted keys, when the deletion asked for them.
     *
     * @since 1.0.0
     */
    public val previous: List<KeyValue> = previousValues.immutableList()

    /**
     * Compares every property.
     *
     * @param other the object to compare with.
     * @return `true` if [other] has the same properties.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is DeleteResult &&
        other.header == header &&
        other.deleted == deleted &&
        other.previous == previous

    /**
     * Combines every property.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        var result = header.hashCode()
        result = result * PRIME + deleted.hashCode()
        result = result * PRIME + previous.hashCode()
        return result
    }

    /**
     * Shows the properties; bytes only by their size.
     *
     * @return the value as text.
     * @since 1.0.0
     */
    override fun toString(): String =
        "DeleteResult(header=$header, deleted=$deleted, previous=<${previous.size} items>)"

    private companion object {
        const val PRIME: Int = 31
    }
}
