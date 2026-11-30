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
 * The description of one protobuf message of the etcd API: its full [name] and its [fields].
 *
 * A schema is an object that declares its fields once, in the order of the proto file, and is immutable afterwards;
 * it is safe to share between threads.
 *
 * @property name the full name of the message, such as `etcdserverpb.RangeRequest`.
 * @since 1.0.0
 */
@DavilsInternal
public abstract class Schema protected constructor(public val name: String) {
    private val declared: MutableList<Field> = mutableListOf()
    private val byNumber: Map<Int, Field> by lazy { declared.associateBy(Field::number) }

    /**
     * The fields of this message, in the order of their declaration.
     *
     * @since 1.0.0
     */
    public val fields: List<Field> by lazy { declared.toList() }

    /**
     * Finds the field with the given number.
     *
     * @param number the number of the field on the wire.
     * @return the field, or `null` if this message has no field with that number.
     * @since 1.0.0
     */
    public fun fieldOrNull(number: Int): Field? = byNumber[number]

    /**
     * Declares a field of this message.
     *
     * @param number the number of the field on the wire.
     * @param name the name of the field in the proto file.
     * @param kind the type of the values of the field.
     * @param isRepeated whether the field holds a list.
     * @param oneOf the `oneof` the field belongs to, or `null`.
     * @param target the schema of the messages the field holds, only for [FieldKind.MESSAGE].
     * @return the declared field.
     * @throws IllegalArgumentException if the number is used already or the target does not match the kind.
     * @since 1.0.0
     */
    protected fun field(
        number: Int,
        name: String,
        kind: FieldKind,
        isRepeated: Boolean = false,
        oneOf: String? = null,
        target: (() -> Schema)? = null,
    ): Field {
        require(declared.none { field -> field.number == number }) { "A field number is declared twice" }
        require(kind == FieldKind.MESSAGE == (target != null)) { "Only a message field names a target" }
        val field = Field(
            owner = this.name,
            number = number,
            name = name,
            kind = kind,
            isRepeated = isRepeated,
            oneOf = oneOf,
            target = target,
        )
        declared += field
        return field
    }

    /**
     * Shows the full name of the message.
     *
     * @return the name.
     * @since 1.0.0
     */
    override fun toString(): String = name
}
