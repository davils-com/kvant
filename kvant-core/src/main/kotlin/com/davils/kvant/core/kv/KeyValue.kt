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

package com.davils.kvant.core.kv

import kotlinx.io.bytestring.ByteString

/**
 * One key of etcd with its value and its metadata.
 *
 * A key-value is immutable and safe to share between threads. [toString] shows the key and the value only by their
 * sizes, because either may be secret.
 *
 * @property key the key; inside a namespace, without the prefix of the namespace.
 * @property value the value; empty when the request asked for keys only.
 * @property createRevision the revision of the last creation of the key.
 * @property modRevision the revision of the last change of the key.
 * @property version how often the key changed since its creation, starting at 1; a deletion resets it to 0.
 * @property lease the ID of the lease the key is attached to, or 0 for none.
 * @since 1.0.0
 */
public class KeyValue internal constructor(
    public val key: ByteString,
    public val value: ByteString,
    public val createRevision: Long,
    public val modRevision: Long,
    public val version: Long,
    public val lease: Long,
) {
    /**
     * Compares every property.
     *
     * @param other the object to compare with.
     * @return `true` if [other] has the same properties.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is KeyValue &&
        other.key == key &&
        other.value == value &&
        other.createRevision == createRevision &&
        other.modRevision == modRevision &&
        other.version == version &&
        other.lease == lease

    /**
     * Combines every property.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        var result = key.hashCode()
        result = result * PRIME + value.hashCode()
        result = result * PRIME + createRevision.hashCode()
        result = result * PRIME + modRevision.hashCode()
        result = result * PRIME + version.hashCode()
        result = result * PRIME + lease.hashCode()
        return result
    }

    /**
     * Shows the properties; bytes only by their size.
     *
     * @return the value as text.
     * @since 1.0.0
     */
    override fun toString(): String =
        "KeyValue(key=<${key.size} bytes>, value=<${value.size} bytes>, createRevision=$createRevision, " +
            "modRevision=$modRevision, version=$version, lease=$lease)"

    private companion object {
        const val PRIME: Int = 31
    }
}
