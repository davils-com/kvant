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

package com.davils.kvant.core.internal.fixture

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.protocol.Message
import io.grpc.ClientCall
import io.grpc.Metadata
import java.util.concurrent.RejectedExecutionException

class RecordingCall(private val isRejecting: Boolean = false) : ClientCall<ByteArray, Message>() {
    var requested: Int = 0
        private set
    var sent: Int = 0
        private set
    var cancels: Int = 0
        private set

    override fun start(responseListener: Listener<Message>, headers: Metadata) = Unit

    override fun request(numMessages: Int) {
        requested += numMessages
    }

    override fun cancel(message: String?, cause: Throwable?) {
        cancels += 1
        if (isRejecting) throw RejectedExecutionException("The event loop has terminated")
    }

    override fun halfClose() = Unit

    override fun sendMessage(message: ByteArray) {
        sent += 1
    }
}
