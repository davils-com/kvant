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

import com.davils.kontinuity.bulkhead.Bulkhead
import com.davils.kontinuity.retry.Retry
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.internal.grpc.Descriptors
import com.davils.kvant.core.internal.transport.EndpointPool
import com.davils.kvant.core.protocol.MessageCodec
import kotlin.time.Duration

internal class InvokerParts(
    val pool: EndpointPool,
    val descriptors: Descriptors,
    val requests: MessageCodec,
    val retry: Retry,
    val bulkhead: Bulkhead?,
    val reporter: Reporter,
    val callTimeout: Duration,
    val connectTimeout: Duration,
    val isLeaderRequired: Boolean,
    val isClosed: () -> Boolean,
)
