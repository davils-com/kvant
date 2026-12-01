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

package com.davils.kvant.core.internal.transport

import com.davils.kontinuity.circuitbreaker.CircuitBreaker
import com.davils.kvant.core.endpoint.Endpoint
import io.grpc.ConnectivityState
import io.grpc.ManagedChannel
import kotlinx.coroutines.sync.Mutex
import kotlin.time.TimeMark

internal class Node(val endpoint: Endpoint, val channel: ManagedChannel, val breaker: CircuitBreaker?) {
    val gateLock: Mutex = Mutex()

    @Volatile
    var verdict: GateVerdict? = null

    @Volatile
    var memberId: Long = 0L

    @Volatile
    var suspectUntil: TimeMark? = null

    val isRefused: Boolean get() = verdict == GateVerdict.REFUSED

    val isSuspect: Boolean get() = suspectUntil?.hasPassedNow() == false

    fun state(isConnecting: Boolean): ConnectivityState = channel.getState(isConnecting)
}
