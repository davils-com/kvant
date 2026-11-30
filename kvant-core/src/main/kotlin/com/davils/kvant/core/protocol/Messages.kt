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
 * Builds a message of a schema, such as `message(RangeRequestMessage) { set(RangeRequestMessage.KEY, key) }`.
 *
 * @param schema the schema of the message.
 * @param block sets the values of the fields.
 * @return the immutable message.
 * @throws IllegalArgumentException if the block sets a field of another schema or a value that does not fit.
 * @since 1.0.0
 */
@DavilsInternal
public fun message(schema: Schema, block: MessageBuilder.() -> Unit = {}): Message {
    val builder = MessageBuilder(schema)
    builder.block()
    return builder.build()
}
