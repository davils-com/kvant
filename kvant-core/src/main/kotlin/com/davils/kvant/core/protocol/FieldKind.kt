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
import com.davils.kvant.core.protocol.internal.WireType

private const val UINT32_MAXIMUM: Long = 0xFFFF_FFFFL

internal val NUMBER_KINDS: Set<FieldKind> = setOf(
    FieldKind.INT64,
    FieldKind.UINT64,
    FieldKind.INT32,
    FieldKind.UINT32,
    FieldKind.ENUM,
)

/**
 * The protobuf type of a [Field], as the etcd API declares it.
 *
 * Every numeric kind and [ENUM] holds a [Long], [BOOL] a [Boolean], [BYTES] a [kotlinx.io.bytestring.ByteString],
 * [STRING] a [String] and [MESSAGE] a [Message].
 *
 * @since 1.0.0
 */
@DavilsInternal
public enum class FieldKind(internal val wireType: Int, internal val bounds: LongRange? = null) {
    /**
     * A signed 64-bit integer, encoded as a varint in two's complement.
     *
     * @since 1.0.0
     */
    INT64(WireType.VARINT),

    /**
     * An unsigned 64-bit integer, held in the bits of a [Long], so values above [Long.MAX_VALUE] are negative.
     *
     * @since 1.0.0
     */
    UINT64(WireType.VARINT),

    /**
     * A signed 32-bit integer, held in a [Long] within the range of an [Int].
     *
     * @since 1.0.0
     */
    INT32(WireType.VARINT, Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()),

    /**
     * An unsigned 32-bit integer, held in a [Long] from 0 to 4294967295.
     *
     * @since 1.0.0
     */
    UINT32(WireType.VARINT, 0L..UINT32_MAXIMUM),

    /**
     * An open enumeration, held in a [Long] within the range of an [Int]; a number the schema does not name is kept.
     *
     * @since 1.0.0
     */
    ENUM(WireType.VARINT, Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()),

    /**
     * A boolean, encoded as the varint 0 or 1.
     *
     * @since 1.0.0
     */
    BOOL(WireType.VARINT, 0L..1L),

    /**
     * Opaque bytes, such as a key or a value of etcd.
     *
     * @since 1.0.0
     */
    BYTES(WireType.LENGTH),

    /**
     * Text, encoded as strict UTF-8.
     *
     * @since 1.0.0
     */
    STRING(WireType.LENGTH),

    /**
     * A nested message of another [Schema].
     *
     * @since 1.0.0
     */
    MESSAGE(WireType.LENGTH),
    ;

    internal val isScalar: Boolean get() = wireType == WireType.VARINT

    internal fun fits(value: Long): Boolean = bounds?.contains(value) != false
}
