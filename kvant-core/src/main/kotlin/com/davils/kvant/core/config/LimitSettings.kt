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
import com.davils.kvant.core.Limits
import com.davils.kvant.core.internal.checkLimit

/**
 * The limits a client keeps, so that neither a mistake of its caller nor a misbehaving member can exhaust its
 * memory.
 *
 * Every limit lies between its minimum and the hard bound in [Limits]. Limits are immutable and safe to share
 * between threads.
 *
 * @since 1.0.0
 */
public class LimitSettings internal constructor(builder: LimitSettingsBuilder) : Validatable {
    /**
     * The largest request a client sends, in bytes; a larger one is refused with
     * [com.davils.kvant.core.ClientViolationCodes.REQUEST_TOO_LARGE] before it is sent. etcd refuses requests above
     * its `--max-request-bytes`, 1.5 MiB by default.
     *
     * @since 1.0.0
     */
    public val maxRequestBytes: Int = builder.maxRequestBytes

    /**
     * The largest response a client reads, in bytes; a larger one fails the call with
     * [com.davils.kvant.core.failure.EtcdFailure.Malformed]. A read of many keys needs a limit or
     * [com.davils.kvant.core.kv.KeyValueStore.list].
     *
     * @since 1.0.0
     */
    public val maxResponseBytes: Int = builder.maxResponseBytes

    /**
     * The most conditions and the most operations of each branch of a transaction; etcd refuses more than its
     * `--max-txn-ops`, 128 by default.
     *
     * @since 1.0.0
     */
    public val maxTransactionOperations: Int = builder.maxTransactionOperations

    /**
     * The most watches that share one stream; a further watch fails with
     * [com.davils.kvant.core.ClientViolationCodes.TOO_MANY_WATCHES].
     *
     * @since 1.0.0
     */
    public val maxWatchesPerStream: Int = builder.maxWatchesPerStream

    /**
     * How many responses a watch buffers for its collector; when the buffer is full, the stream of the watch waits.
     *
     * @since 1.0.0
     */
    public val watchBuffer: Int = builder.watchBuffer

    /**
     * The most events of one watch response that etcd split into fragments; a larger response fails the watch with
     * [com.davils.kvant.core.failure.EtcdFailure.Malformed].
     *
     * @since 1.0.0
     */
    public val maxFragmentEvents: Int = builder.maxFragmentEvents

    /**
     * The most values one answer of etcd may hold, a nested message counting four times; an answer with more fails
     * with [com.davils.kvant.core.failure.EtcdFailure.Malformed].
     *
     * @since 1.0.0
     */
    public val maxResponseValues: Int = builder.maxResponseValues

    /**
     * The largest snapshot a client streams, in bytes.
     *
     * @since 1.0.0
     */
    public val maxSnapshotBytes: Long = builder.maxSnapshotBytes

    /**
     * Reports a limit outside of its bounds with the code
     * [com.davils.kvant.core.ClientViolationCodes.INVALID_LIMIT].
     *
     * @receiver the validation that collects the violations.
     * @since 1.0.0
     */
    override fun ValidationScope.validate() {
        checkLimit(::maxRequestBytes, maxRequestBytes.toLong(), 1L..Limits.MAX_REQUEST_BYTES.toLong())
        checkLimit(::maxResponseBytes, maxResponseBytes.toLong(), 1L..Limits.MAX_RESPONSE_BYTES.toLong())
        checkLimit(
            ::maxTransactionOperations,
            maxTransactionOperations.toLong(),
            1L..Limits.MAX_TRANSACTION_OPERATIONS.toLong(),
        )
        checkLimit(::maxWatchesPerStream, maxWatchesPerStream.toLong(), 1L..Limits.MAX_WATCHES_PER_STREAM.toLong())
        checkLimit(::watchBuffer, watchBuffer.toLong(), 1L..Limits.MAX_WATCH_BUFFER.toLong())
        checkLimit(::maxFragmentEvents, maxFragmentEvents.toLong(), 1L..Limits.MAX_FRAGMENT_EVENTS.toLong())
        checkLimit(::maxResponseValues, maxResponseValues.toLong(), 1L..Limits.MAX_RESPONSE_VALUES.toLong())
        checkLimit(::maxSnapshotBytes, maxSnapshotBytes, 1L..Limits.MAX_SNAPSHOT_BYTES)
    }

    /**
     * Shows every limit.
     *
     * @return the limits as text.
     * @since 1.0.0
     */
    override fun toString(): String =
        "LimitSettings(maxRequestBytes=$maxRequestBytes, maxResponseBytes=$maxResponseBytes, " +
            "maxTransactionOperations=$maxTransactionOperations, maxWatchesPerStream=$maxWatchesPerStream, " +
            "watchBuffer=$watchBuffer, maxFragmentEvents=$maxFragmentEvents, " +
            "maxResponseValues=$maxResponseValues, maxSnapshotBytes=$maxSnapshotBytes)"
}
