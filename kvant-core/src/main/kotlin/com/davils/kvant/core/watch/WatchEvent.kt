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

package com.davils.kvant.core.watch

import com.davils.kvant.core.kv.KeyValue

/**
 * One change a watch reports.
 *
 * An event is immutable and safe to share between threads.
 *
 * @property type whether the key was written or deleted.
 * @property kv the key after the change; after a deletion, only its key and its revision are set.
 * @property previous the key before the change, when the watch asked for it and the key existed.
 * @since 1.0.0
 */
public class WatchEvent internal constructor(
    public val type: WatchEventType,
    public val kv: KeyValue,
    public val previous: KeyValue?,
) {
    /**
     * Compares every property.
     *
     * @param other the object to compare with.
     * @return `true` if [other] has the same properties.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is WatchEvent &&
        other.type == type &&
        other.kv == kv &&
        other.previous == previous

    /**
     * Combines every property.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        var result = type.hashCode()
        result = result * PRIME + kv.hashCode()
        result = result * PRIME + previous.hashCode()
        return result
    }

    /**
     * Shows the properties; bytes only by their size.
     *
     * @return the value as text.
     * @since 1.0.0
     */
    override fun toString(): String = "WatchEvent(type=$type, kv=$kv, previous=${previous ?: "none"})"

    private companion object {
        const val PRIME: Int = 31
    }
}
