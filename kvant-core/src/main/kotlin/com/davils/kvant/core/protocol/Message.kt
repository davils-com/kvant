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
import kotlinx.io.bytestring.ByteString

private val EMPTY_BYTES: ByteString = ByteString()

/**
 * One protobuf message of the etcd API: the values of the fields of its [schema] that are set.
 *
 * A message is immutable and safe to share between threads. A field that is not set reads as its default: `0`,
 * `false`, empty bytes, an empty string, `null` for a message and an empty list for a repeated field. Two messages are
 * equal when they have the same schema and the same values. [toString] never shows the content of a string or of
 * bytes, because a password or a key may be among them.
 *
 * @property schema the description of the message.
 * @since 1.0.0
 */
@DavilsInternal
public class Message internal constructor(public val schema: Schema, private val values: Map<Int, Any>) {
    /**
     * Tells whether a field is set; a repeated field is set when it holds at least one value.
     *
     * @param field a field of [schema].
     * @return `true` if the field holds a value.
     * @throws IllegalArgumentException if the field does not belong to [schema].
     * @since 1.0.0
     */
    public fun has(field: Field): Boolean = valueOf(field) != null

    /**
     * Reads a numeric or enum field.
     *
     * @param field a field of [schema] of a numeric kind or [FieldKind.ENUM].
     * @return the value, or `0` if it is not set.
     * @throws IllegalArgumentException if the field does not belong to [schema] or is of another kind.
     * @since 1.0.0
     */
    public fun long(field: Field): Long = single(field, FieldKind::isScalar) as Long? ?: 0L

    /**
     * Reads a boolean field.
     *
     * @param field a field of [schema] of the kind [FieldKind.BOOL].
     * @return the value, or `false` if it is not set.
     * @throws IllegalArgumentException if the field does not belong to [schema] or is of another kind.
     * @since 1.0.0
     */
    public fun bool(field: Field): Boolean = single(field) { kind -> kind == FieldKind.BOOL } as Boolean? ?: false

    /**
     * Reads a bytes field.
     *
     * @param field a field of [schema] of the kind [FieldKind.BYTES].
     * @return the value, or empty bytes if it is not set.
     * @throws IllegalArgumentException if the field does not belong to [schema] or is of another kind.
     * @since 1.0.0
     */
    public fun bytes(field: Field): ByteString =
        single(field) { kind -> kind == FieldKind.BYTES } as ByteString? ?: EMPTY_BYTES

    /**
     * Reads a string field.
     *
     * @param field a field of [schema] of the kind [FieldKind.STRING].
     * @return the value, or an empty string if it is not set.
     * @throws IllegalArgumentException if the field does not belong to [schema] or is of another kind.
     * @since 1.0.0
     */
    public fun string(field: Field): String = single(field) { kind -> kind == FieldKind.STRING } as String? ?: ""

    /**
     * Reads a message field.
     *
     * @param field a field of [schema] of the kind [FieldKind.MESSAGE].
     * @return the value, or `null` if it is not set.
     * @throws IllegalArgumentException if the field does not belong to [schema] or is of another kind.
     * @since 1.0.0
     */
    public fun message(field: Field): Message? = single(field) { kind -> kind == FieldKind.MESSAGE } as Message?

    /**
     * Reads a repeated numeric or enum field.
     *
     * @param field a repeated field of [schema] of a numeric kind or [FieldKind.ENUM].
     * @return the values in their order, empty if none is set.
     * @throws IllegalArgumentException if the field does not belong to [schema] or is of another kind.
     * @since 1.0.0
     */
    public fun longs(field: Field): List<Long> = repeated(field) { kind -> kind.isScalar && kind != FieldKind.BOOL }

    /**
     * Reads a repeated bytes field.
     *
     * @param field a repeated field of [schema] of the kind [FieldKind.BYTES].
     * @return the values in their order, empty if none is set.
     * @throws IllegalArgumentException if the field does not belong to [schema] or is of another kind.
     * @since 1.0.0
     */
    public fun byteStrings(field: Field): List<ByteString> = repeated(field) { kind -> kind == FieldKind.BYTES }

    /**
     * Reads a repeated string field.
     *
     * @param field a repeated field of [schema] of the kind [FieldKind.STRING].
     * @return the values in their order, empty if none is set.
     * @throws IllegalArgumentException if the field does not belong to [schema] or is of another kind.
     * @since 1.0.0
     */
    public fun strings(field: Field): List<String> = repeated(field) { kind -> kind == FieldKind.STRING }

    /**
     * Reads a repeated message field.
     *
     * @param field a repeated field of [schema] of the kind [FieldKind.MESSAGE].
     * @return the values in their order, empty if none is set.
     * @throws IllegalArgumentException if the field does not belong to [schema] or is of another kind.
     * @since 1.0.0
     */
    public fun messages(field: Field): List<Message> = repeated(field) { kind -> kind == FieldKind.MESSAGE }

    /**
     * Tells which member of a `oneof` is set.
     *
     * @param group the name of the `oneof` in the proto file, such as `request`.
     * @return the member that is set, or `null` if none is.
     * @since 1.0.0
     */
    public fun oneOf(group: String): Field? =
        schema.fields.firstOrNull { field -> field.oneOf == group && values.containsKey(field.number) }

    internal fun valueOf(field: Field): Any? {
        require(schema.fieldOrNull(field.number) === field) { "The field does not belong to the message" }
        return values[field.number]
    }

    /**
     * Compares the schema and the values of two messages.
     *
     * @param other the object to compare with.
     * @return `true` if [other] is a message of the same schema with the same values.
     * @since 1.0.0
     */
    override fun equals(other: Any?): Boolean = other is Message && other.schema === schema && other.values == values

    /**
     * Combines the name of the schema and the values.
     *
     * @return the hash code.
     * @since 1.0.0
     */
    override fun hashCode(): Int = schema.name.hashCode() * PRIME + values.hashCode()

    /**
     * Shows the fields that are set, with numbers and booleans in full and only the sizes of bytes, strings and lists.
     *
     * @return the message as text.
     * @since 1.0.0
     */
    override fun toString(): String {
        val shown = schema.fields.mapNotNull { field -> values[field.number]?.let { "${field.name}=${shown(it)}" } }
        return "${schema.name}(${shown.joinToString(", ")})"
    }

    private fun single(field: Field, accepts: (FieldKind) -> Boolean): Any? {
        require(!field.isRepeated && accepts(field.kind)) { "The field is not of the requested kind" }
        return valueOf(field)
    }

    private fun <T> repeated(field: Field, accepts: (FieldKind) -> Boolean): List<T> {
        require(field.isRepeated && accepts(field.kind)) { "The field is not of the requested kind" }
        @Suppress("UNCHECKED_CAST")
        return valueOf(field) as List<T>? ?: emptyList()
    }

    private companion object {
        const val PRIME: Int = 31

        fun shown(value: Any): String {
            val bytes = (value as? ByteString)?.let { "<${it.size} bytes>" }
            val text = (value as? String)?.let { "<${it.length} chars>" }
            val list = (value as? List<*>)?.let { "<${it.size} values>" }
            return bytes ?: text ?: list ?: value.toString()
        }
    }
}
