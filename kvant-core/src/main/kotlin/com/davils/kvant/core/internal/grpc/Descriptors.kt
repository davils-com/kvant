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
import com.davils.kvant.core.protocol.Rpc
import com.davils.kvant.core.protocol.RpcKind
import io.grpc.MethodDescriptor
import java.util.concurrent.ConcurrentHashMap

internal class Descriptors(private val responses: MessageCodec) {
    private val cache: MutableMap<String, MethodDescriptor<ByteArray, Message>> = ConcurrentHashMap()

    fun of(rpc: Rpc): MethodDescriptor<ByteArray, Message> = cache.getOrPut(rpc.fullName) { built(rpc) }

    private fun built(rpc: Rpc): MethodDescriptor<ByteArray, Message> {
        val builder = MethodDescriptor.newBuilder(BytesMarshaller, MessageMarshaller(rpc.response, responses))
        builder.setType(typeOf(rpc.kind))
        builder.setFullMethodName(rpc.fullName)
        return builder.build()
    }

    private companion object {
        fun typeOf(kind: RpcKind): MethodDescriptor.MethodType = when (kind) {
            RpcKind.UNARY -> MethodDescriptor.MethodType.UNARY
            RpcKind.SERVER_STREAMING -> MethodDescriptor.MethodType.SERVER_STREAMING
            RpcKind.BIDI_STREAMING -> MethodDescriptor.MethodType.BIDI_STREAMING
        }
    }
}
