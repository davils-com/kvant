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

import kotlinx.io.bytestring.ByteString

/**
 * The reads and writes of one attempt of a transaction of software transactional memory.
 *
 * Writes are buffered and reach etcd only when the attempt commits; reads see the writes of the attempt.
 *
 * @since 1.0.0
 */
public interface StmTransaction {
    /**
     * Reads a key.
     *
     * @param key the key.
     * @return its value, or `null` if it does not exist.
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun get(key: ByteString): ByteString?

    /**
     * Reads the modification revision of a key.
     *
     * @param key the key.
     * @return the revision, or `0` if the key does not exist.
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun modRevision(key: ByteString): Long

    /**
     * Writes a key when the attempt commits.
     *
     * @param key the key.
     * @param value the value.
     * @param lease the lease the key belongs to, or `0` for none.
     * @since 1.0.0
     */
    public fun put(key: ByteString, value: ByteString, lease: Long = 0L)

    /**
     * Deletes a key when the attempt commits.
     *
     * @param key the key.
     * @since 1.0.0
     */
    public fun delete(key: ByteString)
}
