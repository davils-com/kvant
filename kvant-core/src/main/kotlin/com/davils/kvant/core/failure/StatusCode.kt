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

package com.davils.kvant.core.failure

/**
 * The status code of gRPC that a failed call ended with.
 *
 * @property value the number of the code on the wire.
 * @since 1.0.0
 */
public enum class StatusCode(public val value: Int) {
    /**
     * The call succeeded.
     *
     * @since 1.0.0
     */
    OK(0),

    /**
     * The call was cancelled, usually by the caller.
     *
     * @since 1.0.0
     */
    CANCELLED(1),

    /**
     * An error without a better code.
     *
     * @since 1.0.0
     */
    UNKNOWN(2),

    /**
     * The request is invalid regardless of the state of the server.
     *
     * @since 1.0.0
     */
    INVALID_ARGUMENT(3),

    /**
     * The deadline passed before the call completed.
     *
     * @since 1.0.0
     */
    DEADLINE_EXCEEDED(4),

    /**
     * A requested entity was not found.
     *
     * @since 1.0.0
     */
    NOT_FOUND(5),

    /**
     * An entity to create exists already.
     *
     * @since 1.0.0
     */
    ALREADY_EXISTS(6),

    /**
     * The caller may not do this.
     *
     * @since 1.0.0
     */
    PERMISSION_DENIED(7),

    /**
     * A quota or a size limit was exhausted.
     *
     * @since 1.0.0
     */
    RESOURCE_EXHAUSTED(8),

    /**
     * The server is not in the state the call needs.
     *
     * @since 1.0.0
     */
    FAILED_PRECONDITION(9),

    /**
     * The call was aborted, usually by a concurrency conflict.
     *
     * @since 1.0.0
     */
    ABORTED(10),

    /**
     * A value lies outside of the valid range, such as a compacted revision.
     *
     * @since 1.0.0
     */
    OUT_OF_RANGE(11),

    /**
     * The server does not offer the method, such as an older etcd.
     *
     * @since 1.0.0
     */
    UNIMPLEMENTED(12),

    /**
     * An internal error of the server or of the transport.
     *
     * @since 1.0.0
     */
    INTERNAL(13),

    /**
     * The server cannot be reached or cannot serve right now.
     *
     * @since 1.0.0
     */
    UNAVAILABLE(14),

    /**
     * Data was lost or corrupted.
     *
     * @since 1.0.0
     */
    DATA_LOSS(15),

    /**
     * The call carries no valid credentials.
     *
     * @since 1.0.0
     */
    UNAUTHENTICATED(16),
    ;

    /**
     * The codes by their number.
     *
     * @since 1.0.0
     */
    public companion object {
        private val BY_VALUE: Map<Int, StatusCode> = entries.associateBy(StatusCode::value)

        /**
         * Finds the code with the given number.
         *
         * @param value the number of the code on the wire.
         * @return the code, or [UNKNOWN] for a number gRPC does not define.
         * @since 1.0.0
         */
        public fun of(value: Int): StatusCode = BY_VALUE[value] ?: UNKNOWN
    }
}
