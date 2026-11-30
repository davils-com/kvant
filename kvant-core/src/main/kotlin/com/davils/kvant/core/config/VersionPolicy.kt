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

package com.davils.kvant.core.config

import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kore.core.version.SemanticVersion
import com.davils.kvant.core.ClientViolationCodes

/**
 * Which versions of etcd a client works with.
 *
 * Before a client sends its first call to a member, it asks the member for its version; a member older than
 * [minimum] is refused while [isOlderRefused] is set, and reported by
 * [com.davils.kvant.core.telemetry.ClientEvent.EndpointRefused]. A policy is immutable and safe to share between
 * threads.
 *
 * @property minimum the oldest version a member may run; at least [SUPPORTED_MINIMUM].
 * @property isOlderRefused whether an older member is refused instead of used.
 * @since 1.0.0
 */
public class VersionPolicy internal constructor(
    public val minimum: SemanticVersion,
    public val isOlderRefused: Boolean,
) : Validatable {
    /**
     * Reports a minimum below [SUPPORTED_MINIMUM] with the code
     * [com.davils.kvant.core.ClientViolationCodes.VERSION_TOO_OLD].
     *
     * @receiver the validation that collects the violations.
     * @since 1.0.0
     */
    override fun ValidationScope.validate() {
        if (minimum >= SUPPORTED_MINIMUM) return
        fail(
            ::minimum,
            "must be at least $SUPPORTED_MINIMUM",
            ClientViolationCodes.VERSION_TOO_OLD,
        )
    }

    /**
     * Shows the minimum and whether older members are refused.
     *
     * @return the policy as text.
     * @since 1.0.0
     */
    override fun toString(): String = "VersionPolicy(minimum=$minimum, isOlderRefused=$isOlderRefused)"

    /**
     * The versions kvant supports.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The oldest version of etcd kvant supports: 3.5.0.
         *
         * @since 1.0.0
         */
        public val SUPPORTED_MINIMUM: SemanticVersion = SemanticVersion(major = 3, minor = 5, patch = 0)
    }
}
