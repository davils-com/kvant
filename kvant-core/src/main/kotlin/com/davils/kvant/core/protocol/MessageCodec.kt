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
import com.davils.kore.core.collection.immutableList
import com.davils.kore.core.collection.immutableMap
import com.davils.kore.core.failure.isolated
import com.davils.kvant.core.protocol.internal.ProtoReader
import com.davils.kvant.core.protocol.internal.ProtoWriter
import com.davils.kvant.core.protocol.internal.WireType
import kotlinx.io.bytestring.ByteString

/**
 * Writes and reads the protobuf messages of the etcd API, strictly and within [limits].
 *
 * A message read back equals the message written: a field outside of a `oneof` that holds its default value is
 * neither written nor kept when it is read.
 *
 * Reading refuses what a lenient protobuf runtime would accept and etcd never sends: a singular field or two members
 * of a `oneof` that appear more than once, a varint written with more bytes than its value needs, a number outside of
 * the range of its kind, a boolean other than 0 or 1, a string that is not valid UTF-8 and wire types that do not
 * match the schema. Fields the schema does not know are skipped, so a newer server can add fields. A codec is
 * immutable and safe to share between threads.
 *
 * @property limits the bounds of every message.
 * @since 1.0.0
 */
@DavilsInternal
public class MessageCodec(public val limits: CodecLimits = CodecLimits.DEFAULT) {
    /**
     * Writes a message.
     *
     * A member of a `oneof` is always written, even with its default value. Repeated scalars are written packed.
     *
     * @param message the message to write.
     * @return the bytes of the message.
     * @throws MalformedMessageException if the message nests deeper than [CodecLimits.maxDepth] or is larger than
     *   [CodecLimits.maxMessageBytes].
     * @since 1.0.0
     */
    public fun encode(message: Message): ByteArray {
        val writer = ProtoWriter(limits.maxMessageBytes)
        write(message, writer, depth = 1)
        return writer.toByteArray()
    }

    /**
     * Reads a message of the given schema.
     *
     * @param schema the schema the bytes must follow.
     * @param bytes the bytes of the message.
     * @return the message.
     * @throws MalformedMessageException if the bytes are not a valid message of the schema or exceed [limits].
     * @since 1.0.0
     */
    public fun decode(schema: Schema, bytes: ByteArray): Message {
        if (bytes.size > limits.maxMessageBytes) throw MalformedMessageException("the message is too large")
        return read(schema = schema, reader = ProtoReader.of(bytes), depth = 1, budget = Budget(limits.maxFields))
    }

    /**
     * Shows the limits.
     *
     * @return the codec as text.
     * @since 1.0.0
     */
    override fun toString(): String = "MessageCodec($limits)"

    private fun write(message: Message, writer: ProtoWriter, depth: Int) {
        if (depth > limits.maxDepth) throw MalformedMessageException("messages nest too deep")
        message.schema.fields.forEach { field ->
            val value = message.valueOf(field) ?: return@forEach
            if (field.isRepeated) {
                return@forEach writeRepeated(
                    field = field,
                    values = value as List<*>,
                    writer = writer,
                    depth = depth,
                )
            }
            writeSingle(field = field, value = value, writer = writer, depth = depth)
        }
    }

    private fun writeRepeated(field: Field, values: List<*>, writer: ProtoWriter, depth: Int) {
        val items = values.filterNotNull()
        if (!field.kind.isScalar) {
            return items.forEach { item ->
                writeSingle(
                    field = field,
                    value = item,
                    writer = writer,
                    depth = depth,
                )
            }
        }
        val packed = ProtoWriter(limits.maxMessageBytes)
        items.forEach { item -> packed.varint(scalarBits(item)) }
        writer.lengthDelimited(field.number, packed.toByteArray())
    }

    private fun writeSingle(field: Field, value: Any, writer: ProtoWriter, depth: Int) {
        when (value) {
            is Message -> {
                writer.lengthDelimited(field.number, child(value, depth))
            }

            is ByteString -> {
                writer.lengthDelimited(field.number, value.toByteArray())
            }

            is String -> {
                writer.lengthDelimited(field.number, value.encodeToByteArray())
            }

            is Long, is Boolean -> {
                writer.tag(field = field.number, wireType = WireType.VARINT)
                writer.varint(scalarBits(value))
            }
        }
    }

    private fun child(message: Message, depth: Int): ByteArray {
        val writer = ProtoWriter(limits.maxMessageBytes)
        write(message, writer, depth + 1)
        return writer.toByteArray()
    }

    private fun read(schema: Schema, reader: ProtoReader, depth: Int, budget: Budget): Message {
        if (depth > limits.maxDepth) throw MalformedMessageException("messages nest too deep")
        val state = ReadState(schema = schema, depth = depth, budget = budget)
        while (reader.hasMore) {
            reader.next()
            budget.charge(cost = 1)
            readField(schema.fieldOrNull(reader.field), reader, state)
        }
        return Message(schema, state.values())
    }

    private fun readField(field: Field?, reader: ProtoReader, state: ReadState) {
        if (field == null) return reader.skip()
        if (field.isRepeated) return readRepeated(field, reader, state)
        state.claim(field)
        val value = readSingle(field, reader, state)
        val isKept = field.oneOf != null || !isDefaultValue(value)
        if (isKept) state.put(field.number, value)
    }

    private fun readRepeated(field: Field, reader: ProtoReader, state: ReadState) {
        val isPacked = field.kind.isScalar && reader.wireType == WireType.LENGTH
        if (!isPacked) return state.append(number = field.number, value = readSingle(field, reader, state))
        val packed = reader.window()
        while (packed.hasMore) {
            state.budget.charge(cost = 1)
            state.append(number = field.number, value = scalar(field.kind, packed.varint()))
        }
    }

    private fun readSingle(field: Field, reader: ProtoReader, state: ReadState): Any {
        if (reader.wireType != field.kind.wireType) {
            throw MalformedMessageException(
                "field ${field.number} has the wrong wire type",
            )
        }
        return when (field.kind) {
            FieldKind.MESSAGE -> {
                nested(
                    schema = field.messageSchema,
                    reader = reader.window(),
                    depth = state.depth + 1,
                    budget = state.budget,
                )
            }

            FieldKind.BYTES -> {
                ByteString(reader.window().remaining())
            }

            FieldKind.STRING -> {
                utf8(reader.window().remaining())
            }

            FieldKind.INT64, FieldKind.UINT64, FieldKind.INT32, FieldKind.UINT32 -> {
                scalar(field.kind, reader.varint())
            }

            FieldKind.ENUM, FieldKind.BOOL -> {
                scalar(field.kind, reader.varint())
            }
        }
    }

    private fun nested(schema: Schema, reader: ProtoReader, depth: Int, budget: Budget): Message {
        budget.charge(cost = NESTED_COST)
        return read(schema = schema, reader = reader, depth = depth, budget = budget)
    }

    private class Budget(private var remaining: Int) {
        fun charge(cost: Int) {
            remaining -= cost
            if (remaining < 0) throw MalformedMessageException("the message holds too many values")
        }
    }

    private class Repeated(val items: MutableList<Any>)

    private class ReadState(private val schema: Schema, val depth: Int, val budget: Budget) {
        private val fields: MutableMap<Int, Any> = mutableMapOf()

        fun claim(field: Field) {
            if (fields.containsKey(field.number)) throw MalformedMessageException("field ${field.number} repeats")
            val group = field.oneOf
            val isChosen =
                group != null && schema.fields.any { other -> other.oneOf == group && other.number in fields }
            if (isChosen) throw MalformedMessageException("a oneof is set twice")
            fields[field.number] = Claimed
        }

        fun put(number: Int, value: Any) {
            fields[number] = value
        }

        fun append(number: Int, value: Any) {
            val list = fields.getOrPut(number) { Repeated(mutableListOf()) } as Repeated
            list.items += value
        }

        fun values(): Map<Int, Any> {
            val kept = fields.filterValues { value -> value !== Claimed }
            if (kept.isEmpty()) return NO_VALUES
            val frozen = kept.mapValues { (_, value) -> (value as? Repeated)?.run { items.immutableList() } ?: value }
            return frozen.immutableMap()
        }
    }

    private object Claimed

    private companion object {
        const val NESTED_COST: Int = 3
        val NO_VALUES: Map<Int, Any> = emptyMap<Int, Any>().immutableMap()

        fun scalar(kind: FieldKind, raw: Long): Any {
            if (!kind.fits(raw)) throw MalformedMessageException("a number is out of the range of its field")
            if (kind == FieldKind.BOOL) return raw == 1L
            return raw
        }

        fun scalarBits(value: Any): Long = value as? Long ?: (value == true).compareTo(false).toLong()

        fun utf8(bytes: ByteArray): String = isolated { bytes.decodeToString(throwOnInvalidSequence = true) }
            .getOrElse { throw MalformedMessageException("a string is not valid UTF-8") }
    }
}
