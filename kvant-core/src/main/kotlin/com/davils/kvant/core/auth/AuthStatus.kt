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

package com.davils.kvant.core.auth

/**
 * Whether auth is enabled on the cluster.
 *
 * A status is immutable and safe to share between threads.
 *
 * @property isEnabled whether auth is enabled.
 * @property revision the revision of the auth store, which every change of a user, a role or a permission raises.
 * @since 1.0.0
 */
public class AuthStatus internal constructor(
    public val isEnabled: Boolean,
    public val revision: Long,
) {
    /**
     * Compares every property.
     *
     * @param other the object to compare with.
     * @return `true` if [other] has the same properties.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is AuthStatus &&
        other.isEnabled == isEnabled &&
        other.revision == revision

    /**
     * Combines every property.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int {
        var result = isEnabled.hashCode()
        result = result * PRIME + revision.hashCode()
        return result
    }

    /**
     * Shows the properties; bytes only by their size.
     *
     * @return the value as text.
     * @since 1.0.0
     */
    override fun toString(): String = "AuthStatus(isEnabled=$isEnabled, revision=$revision)"

    private companion object {
        const val PRIME: Int = 31
    }
}
