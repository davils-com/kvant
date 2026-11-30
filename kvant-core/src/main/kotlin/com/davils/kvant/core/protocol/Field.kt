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

package com.davils.kvant.core.protocol

import com.davils.kore.core.annotation.DavilsInternal

/**
 * One field of a [Schema]: its number on the wire, its name in the proto file, its [kind] and whether it repeats or
 * belongs to a `oneof`.
 *
 * A field is created by its schema and compared by identity.
 *
 * @since 1.0.0
 */
@DavilsInternal
public class Field internal constructor(
    /**
     * The full name of the message that declares this field, such as `etcdserverpb.RangeRequest`.
     *
     * @since 1.0.0
     */
    public val owner: String,
    /**
     * The number of the field on the wire, from 1 to 536870911.
     *
     * @since 1.0.0
     */
    public val number: Int,
    /**
     * The name of the field in the proto file, such as `range_end`.
     *
     * @since 1.0.0
     */
    public val name: String,
    /**
     * The type of the values of this field.
     *
     * @since 1.0.0
     */
    public val kind: FieldKind,
    /**
     * Whether the field holds a list of values; a repeated scalar is written packed.
     *
     * @since 1.0.0
     */
    public val isRepeated: Boolean,
    /**
     * The name of the `oneof` this field belongs to, or `null`; a member of a `oneof` is written even when it holds
     * its default value.
     *
     * @since 1.0.0
     */
    public val oneOf: String?,
    private val target: (() -> Schema)?,
) {
    /**
     * The schema of the messages this field holds.
     *
     * @throws IllegalStateException if the field is not of the kind [FieldKind.MESSAGE].
     * @since 1.0.0
     */
    public val messageSchema: Schema get() = checkNotNull(target) { "The field holds no messages" }()

    /**
     * Shows the owner, the name and the number, such as `etcdserverpb.RangeRequest.key(1)`.
     *
     * @return the field as text.
     * @since 1.0.0
     */
    override fun toString(): String = "$owner.$name($number)"
}
