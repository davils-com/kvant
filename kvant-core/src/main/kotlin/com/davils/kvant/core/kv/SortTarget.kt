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

/**
 * By which property a range is sorted.
 *
 * @property number the number of the value in the API of etcd.
 * @since 1.0.0
 */
public enum class SortTarget(public val number: Int) {
    /**
     * By the key, byte by byte.
     *
     * @since 1.0.0
     */
    KEY(0),

    /**
     * By the version of the key.
     *
     * @since 1.0.0
     */
    VERSION(1),

    /**
     * By the revision of the creation of the key.
     *
     * @since 1.0.0
     */
    CREATE(2),

    /**
     * By the revision of the last change of the key.
     *
     * @since 1.0.0
     */
    MOD(3),

    /**
     * By the value, byte by byte.
     *
     * @since 1.0.0
     */
    VALUE(4),
    ;

    internal companion object {
        fun of(number: Long): SortTarget? = entries.firstOrNull { entry -> entry.number.toLong() == number }
    }
}
