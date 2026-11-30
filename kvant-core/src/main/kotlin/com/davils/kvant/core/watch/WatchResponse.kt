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

package com.davils.kvant.core.watch

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList
import com.davils.kvant.core.kv.ResponseHeader

/**
 * A batch of changes of one watch, all of one revision or of consecutive revisions, or a notification of progress
 * without changes.
 *
 * A response is immutable and safe to share between threads.
 *
 * @property header the header of the answer; for a notification of progress, its revision is the revision the watch
 *   has seen everything up to.
 * @since 1.0.0
 */
public class WatchResponse internal constructor(
    public val header: ResponseHeader,
    eventsValues: List<WatchEvent>,
) {
    /**
     * The changes in the order of their revisions, empty for a notification of progress.
     *
     * @since 1.0.0
     */
    public val events: List<WatchEvent> = eventsValues.immutableList()

    /**
     * Whether this response only reports progress and carries no change.
     *
     * @since 1.0.0
     */
    public val isProgressNotify: Boolean get() = events.isEmpty()

    /**
     * Compares every property.
     *
     * @param other the object to compare with.
     * @return `true` if [other] has the same properties.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is WatchResponse &&
        other.header == header &&
        other.events == events

    /**
     * Combines every property.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        var result = header.hashCode()
        result = result * PRIME + events.hashCode()
        return result
    }

    /**
     * Shows the properties; bytes only by their size.
     *
     * @return the value as text.
     * @since 1.0.0
     */
    override fun toString(): String = "WatchResponse(header=$header, events=<${events.size} items>)"

    private companion object {
        const val PRIME: Int = 31
    }
}
