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
 * The answer to a read of a key or a range.
 *
 * A result is immutable and safe to share between threads.
 *
 * @property header the header of the answer.
 * @property hasMore whether more keys matched than the limit allowed.
 * @property count how many keys matched in total.
 * @since 1.0.0
 */
public class GetResult internal constructor(
    public val header: ResponseHeader,
    kvsValues: List<KeyValue>,
    public val hasMore: Boolean,
    public val count: Long,
) {
    /**
     * The keys that matched, up to the limit of the read; empty when it asked for the count only.
     *
     * @since 1.0.0
     */
    public val kvs: List<KeyValue> = kvsValues.immutableList()

    /**
     * Compares every property.
     *
     * @param other the object to compare with.
     * @return `true` if [other] has the same properties.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is GetResult &&
        other.header == header &&
        other.kvs == kvs &&
        other.hasMore == hasMore &&
        other.count == count

    /**
     * Combines every property.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        var result = header.hashCode()
        result = result * PRIME + kvs.hashCode()
        result = result * PRIME + hasMore.hashCode()
        result = result * PRIME + count.hashCode()
        return result
    }

    /**
     * Shows the properties; bytes only by their size.
     *
     * @return the value as text.
     * @since 1.0.0
     */
    override fun toString(): String =
        "GetResult(header=$header, kvs=<${kvs.size} items>, hasMore=$hasMore, count=$count)"

    private companion object {
        const val PRIME: Int = 31
    }
}
