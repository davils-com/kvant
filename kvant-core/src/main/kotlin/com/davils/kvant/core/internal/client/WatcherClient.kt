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
import com.davils.kvant.core.internal.request.KeySpace
import com.davils.kvant.core.watch.WatchBuilder
import com.davils.kvant.core.watch.WatchResponse
import com.davils.kvant.core.watch.Watcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.io.bytestring.ByteString

internal class WatcherClient(
    private val space: KeySpace,
    private val hub: WatchHub,
    private val isClosed: () -> Boolean,
) : Watcher {
    override fun watch(key: ByteString, configure: WatchBuilder.() -> Unit): Flow<WatchResponse> = flow {
        if (isClosed()) throw EtcdException(EtcdFailure.Closed)
        val builder = WatchBuilder()
        builder.configure()
        emitAll(hub.watch(space, builder.build(key)))
    }

    override suspend fun requestProgress() {
        if (isClosed()) throw EtcdException(EtcdFailure.Closed)
        hub.requestProgress()
    }
}
