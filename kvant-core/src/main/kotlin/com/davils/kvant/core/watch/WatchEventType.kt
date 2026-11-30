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

/**
 * What happened to a key that a watch reports.
 *
 * @property number the number of the value in the API of etcd.
 * @since 1.0.0
 */
public enum class WatchEventType(public val number: Int) {
    /**
     * The key was written.
     *
     * @since 1.0.0
     */
    PUT(0),

    /**
     * The key was deleted.
     *
     * @since 1.0.0
     */
    DELETE(1),
    ;

    internal companion object {
        fun of(number: Long): WatchEventType? = entries.firstOrNull { entry -> entry.number.toLong() == number }
    }
}
