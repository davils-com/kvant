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

import com.davils.kvant.core.config.LimitSettings
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.internal.request.KeySpace
import com.davils.kvant.core.internal.request.WatchSpec
import com.davils.kvant.core.watch.WatchResponse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

internal class WatchHub(
    private val invoker: Invoker,
    private val scope: CoroutineScope,
    private val limits: LimitSettings,
    private val reporter: Reporter,
) {
    private val shared: WatchStream = created()
    private val isolated: MutableSet<WatchStream> = ConcurrentHashMap.newKeySet()
    private val open: MutableSet<Subscription> = ConcurrentHashMap.newKeySet()

    fun watch(space: KeySpace, spec: WatchSpec): Flow<WatchResponse> = flow {
        val subscription = Subscription(spec, space, limits.watchBuffer)
        val stream = streamFor(spec)
        open += subscription
        try {
            stream.add(subscription)
            coroutineScope {
                spec.progressRequests?.let { requests -> launch { requests.collect { stream.requestProgress() } } }
                while (true) emit(subscription.outbox.receive())
            }
        } finally {
            open -= subscription
            withContext(NonCancellable) {
                stream.remove(subscription)
                isolated -= stream
            }
        }
    }

    suspend fun requestProgress() {
        (isolated + shared).forEach { stream -> stream.requestProgress() }
    }

    fun closeAll(failure: EtcdException) {
        open.forEach { subscription -> subscription.outbox.close(failure) }
    }

    suspend fun failAll(failure: EtcdException) {
        (isolated + shared).forEach { stream -> stream.failAll(failure) }
    }

    private fun streamFor(spec: WatchSpec): WatchStream {
        if (!spec.isIsolated) return shared
        val stream = created()
        isolated += stream
        return stream
    }

    private fun created(): WatchStream = WatchStream(
        invoker = invoker,
        scope = scope,
        limits = limits,
        reporter = reporter,
    )
}
