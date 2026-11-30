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
import io.grpc.ClientCall
import io.grpc.Metadata
import io.grpc.Status

private const val NO_RESPONSE: String = "The server closed the call without exactly one response"

internal class UnaryListener(private val complete: (Result<Message>) -> Unit) : ClientCall.Listener<Message>() {
    private var response: Message? = null
    private var count: Int = 0

    override fun onMessage(message: Message) {
        count += 1
        response = message
    }

    override fun onClose(status: Status, trailers: Metadata) {
        val received = response.takeIf { count <= 1 }
        if (!status.isOk) return complete(Result.failure(status.asException(trailers)))
        if (received == null) {
            return complete(
                Result.failure(Status.INTERNAL.withDescription(NO_RESPONSE).asException()),
            )
        }
        complete(Result.success(received))
    }
}
