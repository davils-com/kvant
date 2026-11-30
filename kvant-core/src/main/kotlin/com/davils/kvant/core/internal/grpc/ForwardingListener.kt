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
import kotlinx.coroutines.channels.Channel as Inbox

internal class ForwardingListener(private val inbox: Inbox<StreamEvent>) : ClientCall.Listener<Message>() {
    override fun onMessage(message: Message) {
        inbox.trySend(StreamEvent.Received(message))
    }

    override fun onClose(status: Status, trailers: Metadata) {
        inbox.trySend(StreamEvent.Closed(status, trailers))
        inbox.close()
    }
}
