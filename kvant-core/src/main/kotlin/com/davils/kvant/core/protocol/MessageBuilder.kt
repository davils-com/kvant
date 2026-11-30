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

import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList
import com.davils.kore.core.collection.immutableMap
import kotlinx.io.bytestring.ByteString

/**
 * Collects the values of a [Message] of one [Schema]; created by [message].
 *
 * Setting a member of a `oneof` clears the other members of that `oneof`, as protobuf does. Setting a field that is
 * not in a `oneof` to its default value, such as `0` or empty bytes, clears it, because protobuf cannot tell the two
 * apart on the wire. A builder is not thread-safe and is used only inside the block of [message].
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsDsl
public class MessageBuilder internal constructor(private val schema: Schema) {
    private val values: MutableMap<Int, Any> = mutableMapOf()

    /**
     * Sets a numeric or enum field.
     *
     * @param field a field of the schema of a numeric kind or [FieldKind.ENUM] that does not repeat.
     * @param value the value, within the range of the kind of the field.
     * @throws IllegalArgumentException if the field does not fit or the value is out of its range.
     * @since 1.0.0
     */
    public operator fun set(field: Field, value: Long) {
        put(field, checkedNumber(field, value), NUMBER_KINDS)
    }

    /**
     * Sets a numeric or enum field from an [Int].
     *
     * @param field a field of the schema of a numeric kind or [FieldKind.ENUM] that does not repeat.
     * @param value the value.
     * @throws IllegalArgumentException if the field does not fit or the value is out of its range.
     * @since 1.0.0
     */
    public operator fun set(field: Field, value: Int) {
        set(field, value.toLong())
    }

    /**
     * Sets a boolean field.
     *
     * @param field a field of the schema of the kind [FieldKind.BOOL] that does not repeat.
     * @param value the value.
     * @throws IllegalArgumentException if the field does not fit.
     * @since 1.0.0
     */
    public operator fun set(field: Field, value: Boolean) {
        put(field, value, setOf(FieldKind.BOOL))
    }

    /**
     * Sets a bytes field.
     *
     * @param field a field of the schema of the kind [FieldKind.BYTES] that does not repeat.
     * @param value the value.
     * @throws IllegalArgumentException if the field does not fit.
     * @since 1.0.0
     */
    public operator fun set(field: Field, value: ByteString) {
        put(field, value, setOf(FieldKind.BYTES))
    }

    /**
     * Sets a string field.
     *
     * @param field a field of the schema of the kind [FieldKind.STRING] that does not repeat.
     * @param value the value.
     * @throws IllegalArgumentException if the field does not fit.
     * @since 1.0.0
     */
    public operator fun set(field: Field, value: String) {
        put(field, value, setOf(FieldKind.STRING))
    }

    /**
     * Sets a message field.
     *
     * @param field a field of the schema of the kind [FieldKind.MESSAGE] that does not repeat.
     * @param value a message of the schema the field holds.
     * @throws IllegalArgumentException if the field or the schema of the message does not fit.
     * @since 1.0.0
     */
    public operator fun set(field: Field, value: Message) {
        put(field, value, setOf(FieldKind.MESSAGE))
        require(value.schema === field.messageSchema) { "The message is of another schema" }
    }

    /**
     * Appends values to a repeated numeric or enum field.
     *
     * @param field a repeated field of the schema of a numeric kind or [FieldKind.ENUM].
     * @param items the values, each within the range of the kind of the field.
     * @throws IllegalArgumentException if the field does not fit or a value is out of its range.
     * @since 1.0.0
     */
    public fun addLongs(field: Field, items: Iterable<Long>) {
        append(field, items.map { item -> checkedNumber(field, item) }, NUMBER_KINDS)
    }

    /**
     * Appends values to a repeated bytes field.
     *
     * @param field a repeated field of the schema of the kind [FieldKind.BYTES].
     * @param items the values.
     * @throws IllegalArgumentException if the field does not fit.
     * @since 1.0.0
     */
    public fun addBytes(field: Field, items: Iterable<ByteString>) {
        append(field, items.toList(), setOf(FieldKind.BYTES))
    }

    /**
     * Appends values to a repeated string field.
     *
     * @param field a repeated field of the schema of the kind [FieldKind.STRING].
     * @param items the values.
     * @throws IllegalArgumentException if the field does not fit.
     * @since 1.0.0
     */
    public fun addStrings(field: Field, items: Iterable<String>) {
        append(field, items.toList(), setOf(FieldKind.STRING))
    }

    /**
     * Appends messages to a repeated message field.
     *
     * @param field a repeated field of the schema of the kind [FieldKind.MESSAGE].
     * @param items messages of the schema the field holds.
     * @throws IllegalArgumentException if the field or the schema of a message does not fit.
     * @since 1.0.0
     */
    public fun addMessages(field: Field, items: Iterable<Message>) {
        val checked = items.toList()
        require(checked.all { item -> item.schema === field.messageSchema }) { "A message is of another schema" }
        append(field, checked, setOf(FieldKind.MESSAGE))
    }

    internal fun build(): Message {
        val frozen = values.mapValues { (_, value) -> frozen(value) }
        return Message(schema, frozen.immutableMap())
    }

    private fun put(field: Field, value: Any, accepted: Set<FieldKind>) {
        checkField(field, isRepeated = false, accepted = accepted)
        val group = field.oneOf
        if (group != null) schema.fields.filter { member -> member.oneOf == group }.forEach { values.remove(it.number) }
        if (group == null && isDefaultValue(value)) {
            values.remove(field.number)
            return
        }
        values[field.number] = value
    }

    private fun append(field: Field, items: List<Any>, accepted: Set<FieldKind>) {
        checkField(field, isRepeated = true, accepted = accepted)
        if (items.isEmpty()) return
        @Suppress("UNCHECKED_CAST")
        val existing = (values[field.number] as? List<Any>).orEmpty()
        values[field.number] = existing + items
    }

    private fun checkField(field: Field, isRepeated: Boolean, accepted: Set<FieldKind>) {
        require(schema.fieldOrNull(field.number) === field) { "The field does not belong to the message" }
        require(field.isRepeated == isRepeated && field.kind in accepted) { "The field is not of the given kind" }
    }

    private fun frozen(value: Any): Any {
        if (value !is List<*>) return value
        return value.filterNotNull().immutableList()
    }

    private fun checkedNumber(field: Field, value: Long): Long {
        require(field.kind.fits(value)) { "The value is out of the range of the field" }
        return value
    }
}
