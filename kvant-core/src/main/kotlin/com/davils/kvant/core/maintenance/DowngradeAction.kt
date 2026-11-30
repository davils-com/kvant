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
 * What a downgrade of the cluster does.
 *
 * @property number the number of the value in the API of etcd.
 * @since 1.0.0
 */
public enum class DowngradeAction(public val number: Int) {
    /**
     * Checks whether the cluster can be downgraded to the version.
     *
     * @since 1.0.0
     */
    VALIDATE(0),

    /**
     * Starts the downgrade to the version.
     *
     * @since 1.0.0
     */
    ENABLE(1),

    /**
     * Cancels a running downgrade.
     *
     * @since 1.0.0
     */
    CANCEL(2),
    ;

    internal companion object {
        fun of(number: Long): DowngradeAction? = entries.firstOrNull { entry -> entry.number.toLong() == number }
    }
}
