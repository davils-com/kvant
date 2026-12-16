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

import com.davils.kvant.core.config.ClientConfiguration
import com.davils.kvant.core.internal.request.KeySpace
import com.davils.kvant.core.kv.KeyValueStore
import com.davils.kvant.core.lease.Leases
import com.davils.kvant.core.watch.Watcher

internal class Services(
    val configuration: ClientConfiguration,
    private val invoker: Invoker,
    private val hub: WatchHub,
    private val keeper: LeaseKeeper,
    private val maxTransactionOperations: Int,
    private val isClosed: () -> Boolean,
) {
    fun kv(space: KeySpace): KeyValueStore = KvClient(space, invoker, maxTransactionOperations)

    fun watcher(space: KeySpace): Watcher = WatcherClient(space, hub, isClosed)

    fun leases(space: KeySpace): Leases = LeaseClient(space, invoker, keeper)
}
