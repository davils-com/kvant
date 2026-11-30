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

package com.davils.kvant.core.internal.client

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.Limits
import com.davils.kvant.core.auth.Permission
import com.davils.kvant.core.auth.PermissionBuilder
import com.davils.kvant.core.auth.PermissionType
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.internal.isShowableName
import com.davils.kvant.core.internal.mapping.malformed
import com.davils.kvant.core.internal.request.KeySpace
import com.davils.kvant.core.internal.request.checkKey
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.Rpc
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.PermissionMessage
import kotlinx.io.bytestring.ByteString

internal class AuthCalls(private val invoker: Invoker) {
    suspend fun write(rpc: Rpc, request: Message) {
        invoker.unary(UnaryCall(rpc, request, isWrite = true))
    }

    suspend fun read(rpc: Rpc, request: Message): Message = invoker.unary(UnaryCall(rpc, request, isWrite = false))

    companion object {
        fun checked(name: String): String {
            if (isShowableName(name, Limits.MAX_NAME_LENGTH)) return name
            throw EtcdException(EtcdFailure.Refused(ClientViolationCodes.INVALID_NAME))
        }

        fun rangeEndOf(key: ByteString, configure: PermissionBuilder.() -> Unit): ByteString {
            val builder = PermissionBuilder()
            builder.configure()
            checkKey(key, builder.end)
            return KeySpace.ROOT.rangeEnd(key, builder.end)
        }

        fun permissionOf(message: Message): Permission = Permission(
            type = PermissionType.of(message.long(PermissionMessage.PERM_TYPE)) ?: malformed(),
            key = message.bytes(PermissionMessage.KEY),
            rangeEnd = message.bytes(PermissionMessage.RANGE_END),
        )
    }
}
