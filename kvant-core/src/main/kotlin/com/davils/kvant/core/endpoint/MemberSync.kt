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

package com.davils.kvant.core.endpoint

import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kvant.core.internal.checkDuration
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Keeps the endpoints of a client in step with the membership of the cluster by asking etcd for its members.
 *
 * Every [interval], the client lists the members and takes the client URLs of every started member that is not a
 * learner; a URL that is not a valid endpoint is skipped, and a list that would leave no endpoint is ignored. The
 * endpoints keep the scheme the client was configured with.
 *
 * @since 1.0.0
 */
public class MemberSync internal constructor(builder: MemberSyncBuilder) : Validatable {
    /**
     * How often the members are listed; at least [MIN_INTERVAL].
     *
     * @since 1.0.0
     */
    public val interval: Duration = builder.interval

    /**
     * Reports an interval that is not finite or shorter than [MIN_INTERVAL] with the code
     * [com.davils.kvant.core.ClientViolationCodes.INVALID_DURATION].
     *
     * @receiver the validation that collects the violations.
     * @since 1.0.0
     */
    override fun ValidationScope.validate() {
        checkDuration(property = ::interval, value = interval, minimum = MIN_INTERVAL)
    }

    /**
     * Shows the interval.
     *
     * @return the synchronisation as text.
     * @since 1.0.0
     */
    override fun toString(): String = "MemberSync(interval=$interval)"

    /**
     * The defaults of the synchronisation.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * How often the members are listed unless another interval is given: 5 minutes.
         *
         * @since 1.0.0
         */
        public val DEFAULT_INTERVAL: Duration = 5.minutes

        /**
         * The shortest interval: 1 second.
         *
         * @since 1.0.0
         */
        public val MIN_INTERVAL: Duration = 1.seconds
    }
}
