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

@file:OptIn(DavilsInternal::class)

package com.davils.kvant.core.protocol

import com.davils.kore.core.annotation.DavilsInternal

/**
 * The bounds a [MessageCodec] keeps while it reads or writes a message, so that hostile bytes cannot exhaust the
 * stack or the heap.
 *
 * @property maxMessageBytes the largest message, in bytes, from 1 to [HARD_MAX_MESSAGE_BYTES].
 * @property maxDepth how deep messages may nest, from 1 to [HARD_MAX_DEPTH].
 * @property maxFields how many values a message may hold, counted over every nested message and every element of a
 *   list, from 1 to [HARD_MAX_FIELDS].
 * @throws IllegalArgumentException if a bound is outside of its range.
 * @since 1.0.0
 */
@DavilsInternal
public class CodecLimits(
    public val maxMessageBytes: Int = DEFAULT_MAX_MESSAGE_BYTES,
    public val maxDepth: Int = DEFAULT_MAX_DEPTH,
    public val maxFields: Int = DEFAULT_MAX_FIELDS,
) {
    init {
        require(maxMessageBytes in 1..HARD_MAX_MESSAGE_BYTES) { "maxMessageBytes is out of range" }
        require(maxDepth in 1..HARD_MAX_DEPTH) { "maxDepth is out of range" }
        require(maxFields in 1..HARD_MAX_FIELDS) { "maxFields is out of range" }
    }

    /**
     * Shows the bounds.
     *
     * @return the limits as text.
     * @since 1.0.0
     */
    override fun toString(): String =
        "CodecLimits(maxMessageBytes=$maxMessageBytes, maxDepth=$maxDepth, maxFields=$maxFields)"

    /**
     * The defaults and ceilings of the bounds.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The largest message unless another size is given: 16 MiB.
         *
         * @since 1.0.0
         */
        public const val DEFAULT_MAX_MESSAGE_BYTES: Int = 16 * 1024 * 1024

        /**
         * The ceiling of [maxMessageBytes]: the largest array the JVM allocates.
         *
         * @since 1.0.0
         */
        public const val HARD_MAX_MESSAGE_BYTES: Int = Int.MAX_VALUE - 8

        /**
         * How deep messages nest unless another depth is given: 32, deeper than any message of etcd needs.
         *
         * @since 1.0.0
         */
        public const val DEFAULT_MAX_DEPTH: Int = 32

        /**
         * The ceiling of [maxDepth]: 100, the recursion limit of the protobuf runtimes.
         *
         * @since 1.0.0
         */
        public const val HARD_MAX_DEPTH: Int = 100

        /**
         * How many values a message holds unless another number is given: 4194304.
         *
         * @since 1.0.0
         */
        public const val DEFAULT_MAX_FIELDS: Int = 4_194_304

        /**
         * The ceiling of [maxFields]: 268435456.
         *
         * @since 1.0.0
         */
        public const val HARD_MAX_FIELDS: Int = 268_435_456

        /**
         * The default limits.
         *
         * @since 1.0.0
         */
        public val DEFAULT: CodecLimits = CodecLimits()
    }
}
