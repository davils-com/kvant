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

package com.davils.kvant.concurrency.election

import com.davils.kvant.core.kv.KeyValue
import kotlinx.io.bytestring.ByteString

private const val PRIME: Int = 31

/**
 * The leader of an election as etcd holds it.
 *
 * @property key the key of the leader, relative to the namespace of the election.
 * @property value what the leader proclaimed.
 * @property revision the creation revision of the key, which grows with every new leader and so serves as a
 *   fencing token.
 * @since 1.0.0
 */
public class Leader internal constructor(
    public val key: ByteString,
    public val value: ByteString,
    public val revision: Long,
) {
    /**
     * Compares every property.
     *
     * @param other the other value.
     * @return whether [other] is an equal leader.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean =
        other is Leader && other.key == key && other.value == value && other.revision == revision

    /**
     * Hashes every property.
     *
     * @return the hash.
     * @since 1.0.0
     */
    override fun hashCode(): Int = (key.hashCode() * PRIME + value.hashCode()) * PRIME + revision.hashCode()

    /**
     * Shows the leader by its revision and the sizes of its key and value, never their content.
     *
     * @return the leader as text.
     * @since 1.0.0
     */
    override fun toString(): String = "Leader(key=<${key.size} bytes>, value=<${value.size} bytes>, revision=$revision)"

    internal companion object {
        fun of(kv: KeyValue): Leader = Leader(key = kv.key, value = kv.value, revision = kv.createRevision)
    }
}
