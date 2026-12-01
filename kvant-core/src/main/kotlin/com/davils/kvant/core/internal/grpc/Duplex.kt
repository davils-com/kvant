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
import com.davils.kore.core.concurrency.Guard
import com.davils.kore.core.concurrency.guard
import com.davils.kvant.core.protocol.Message
import io.grpc.ClientCall
import kotlinx.coroutines.channels.ReceiveChannel
import java.util.concurrent.RejectedExecutionException

private const val CLOSED_BY_CLIENT: String = "The stream was closed by the client"

internal class Duplex(private val call: ClientCall<ByteArray, Message>, val inbox: ReceiveChannel<StreamEvent>) {
    private val lock: Guard = guard()
    private var isOpen: Boolean = true

    fun send(request: ByteArray): Boolean = lock.locked { sentLocked(request) }

    fun request(count: Int) {
        lock.locked { if (isOpen) call.request(count) }
    }

    fun cancel() {
        lock.locked { cancelledLocked() }
    }

    private fun sentLocked(request: ByteArray): Boolean {
        if (!isOpen) return false
        call.sendMessage(request)
        return true
    }

    private fun cancelledLocked() {
        if (!isOpen) return
        isOpen = false
        try {
            call.cancel(CLOSED_BY_CLIENT, null)
        } catch (_: RejectedExecutionException) {
            return
        }
    }
}
