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

package com.davils.kvant.core.internal.grpc

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.MessageCodec
import com.davils.kvant.core.protocol.Schema
import io.grpc.MethodDescriptor
import java.io.ByteArrayInputStream
import java.io.InputStream

internal class MessageMarshaller(private val schema: Schema, private val codec: MessageCodec) :
    MethodDescriptor.Marshaller<Message> {
    override fun stream(value: Message): InputStream = ByteArrayInputStream(codec.encode(value))

    override fun parse(stream: InputStream): Message {
        val bytes = stream.use { input -> input.readNBytes(codec.limits.maxMessageBytes + 1) }
        return codec.decode(schema, bytes)
    }
}
