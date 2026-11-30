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

package com.davils.kvant.core.internal.transport

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.internal.client.ChannelSource
import com.davils.kvant.core.protocol.ChannelOpener
import io.grpc.ManagedChannel
import kotlin.time.Duration

internal class OpenerSource(private val opener: ChannelOpener) : ChannelSource {
    override fun open(endpoint: Endpoint): ManagedChannel = opener.open(endpoint)

    override fun close(grace: Duration) = Unit
}
