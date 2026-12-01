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

package com.davils.kvant.core.internal.client

import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.internal.grpc.Duplex
import kotlinx.coroutines.delay

internal class WatchProbe(
    private val invoker: Invoker,
    private val opened: Opened,
    private val ask: suspend (Duplex) -> Unit,
) {
    val liveness: Liveness = Liveness()

    suspend fun run() {
        while (true) {
            delay(invoker.streamProbe)
            if (liveness.isQuiet(invoker.streamProbe)) asked()
            delay(invoker.attemptTimeout)
            if (liveness.isStalled(invoker.attemptTimeout)) return stalled()
        }
    }

    private suspend fun asked() {
        ask(opened.stream)
        liveness.asked()
    }

    private fun stalled() {
        invoker.fault(opened.endpoint, EtcdException(EtcdFailure.DeadlineExceeded))
        opened.stream.cancel()
    }
}
