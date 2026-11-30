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
import com.davils.kvant.core.endpoint.Endpoint
import io.grpc.ManagedChannel

/**
 * Opens the gRPC channel of an endpoint in place of the transport of kvant, so that `kvant-testing` can serve a client
 * from memory.
 *
 * The client owns every channel it receives and shuts it down when it closes.
 *
 * @since 1.0.0
 */
@DavilsInternal
public fun interface ChannelOpener {
    /**
     * Opens the channel of an endpoint.
     *
     * @param endpoint the endpoint.
     * @return a new channel to the endpoint.
     * @since 1.0.0
     */
    public fun open(endpoint: Endpoint): ManagedChannel
}
