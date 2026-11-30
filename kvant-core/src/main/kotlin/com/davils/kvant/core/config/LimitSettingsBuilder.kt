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

import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder
import com.davils.kvant.core.Limits

/**
 * The builder of [LimitSettings], used by `limits { }` of a client.
 *
 * A builder is not thread-safe. Once it was evaluated, every change throws an [IllegalStateException].
 *
 * @since 1.0.0
 */
@DavilsDsl
public class LimitSettingsBuilder internal constructor() : ValidatingBuilder<LimitSettings>() {
    override val subject: String get() = "limits"

    /**
     * See [LimitSettings.maxRequestBytes]; [Limits.DEFAULT_MAX_REQUEST_BYTES] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var maxRequestBytes: Int = Limits.DEFAULT_MAX_REQUEST_BYTES
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [LimitSettings.maxResponseBytes]; [Limits.DEFAULT_MAX_RESPONSE_BYTES] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var maxResponseBytes: Int = Limits.DEFAULT_MAX_RESPONSE_BYTES
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [LimitSettings.maxTransactionOperations]; [Limits.DEFAULT_MAX_TRANSACTION_OPERATIONS] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var maxTransactionOperations: Int = Limits.DEFAULT_MAX_TRANSACTION_OPERATIONS
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [LimitSettings.maxWatchesPerStream]; [Limits.DEFAULT_MAX_WATCHES_PER_STREAM] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var maxWatchesPerStream: Int = Limits.DEFAULT_MAX_WATCHES_PER_STREAM
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [LimitSettings.watchBuffer]; [Limits.DEFAULT_WATCH_BUFFER] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var watchBuffer: Int = Limits.DEFAULT_WATCH_BUFFER
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [LimitSettings.maxFragmentEvents]; [Limits.DEFAULT_MAX_FRAGMENT_EVENTS] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var maxFragmentEvents: Int = Limits.DEFAULT_MAX_FRAGMENT_EVENTS
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [LimitSettings.maxResponseValues]; [Limits.DEFAULT_MAX_RESPONSE_VALUES] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var maxResponseValues: Int = Limits.DEFAULT_MAX_RESPONSE_VALUES
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * See [LimitSettings.maxSnapshotBytes]; [Limits.DEFAULT_MAX_SNAPSHOT_BYTES] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var maxSnapshotBytes: Long = Limits.DEFAULT_MAX_SNAPSHOT_BYTES
        set(value) {
            checkOpen()
            field = value
        }

    override fun assemble(): LimitSettings = LimitSettings(this)
}
