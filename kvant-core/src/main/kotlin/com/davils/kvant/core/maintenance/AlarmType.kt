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
 * What an alarm reports.
 *
 * @property number the number of the value in the API of etcd.
 * @since 1.0.0
 */
public enum class AlarmType(public val number: Int) {
    /**
     * No alarm; used to name every alarm when disarming.
     *
     * @since 1.0.0
     */
    NONE(0),

    /**
     * The database reached its quota; the cluster accepts only reads and deletions until the alarm is disarmed.
     *
     * @since 1.0.0
     */
    NOSPACE(1),

    /**
     * A member detected that its data differs from the other members.
     *
     * @since 1.0.0
     */
    CORRUPT(2),
    ;

    internal companion object {
        fun of(number: Long): AlarmType? = entries.firstOrNull { entry -> entry.number.toLong() == number }
    }
}
