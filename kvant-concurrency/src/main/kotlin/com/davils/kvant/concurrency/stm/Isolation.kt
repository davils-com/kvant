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

package com.davils.kvant.concurrency.stm

/**
 * How isolated a transaction of software transactional memory is from concurrent writers, as in etcd's
 * `concurrency.STM`.
 *
 * @since 1.0.0
 */
public enum class Isolation(
    internal val isPinned: Boolean,
    internal val isReadChecked: Boolean,
    internal val isWriteChecked: Boolean,
    internal val isAlwaysValidated: Boolean = false,
) {
    /**
     * Reads see one revision of the store, and the transaction commits only if neither the keys it read nor the keys
     * it writes changed since; the strongest level.
     *
     * @since 1.0.0
     */
    SERIALIZABLE_SNAPSHOT(isPinned = true, isReadChecked = true, isWriteChecked = true),

    /**
     * Reads see one revision of the store, and the transaction commits only if the keys it read did not change.
     *
     * @since 1.0.0
     */
    SERIALIZABLE(isPinned = true, isReadChecked = true, isWriteChecked = false),

    /**
     * Each key is read once at the latest revision, and the transaction commits only if the keys it read did not
     * change.
     *
     * @since 1.0.0
     */
    REPEATABLE_READS(isPinned = false, isReadChecked = true, isWriteChecked = false, isAlwaysValidated = true),

    /**
     * Each key is read once at the latest revision, and the transaction always commits.
     *
     * @since 1.0.0
     */
    READ_COMMITTED(isPinned = false, isReadChecked = false, isWriteChecked = false),
}
