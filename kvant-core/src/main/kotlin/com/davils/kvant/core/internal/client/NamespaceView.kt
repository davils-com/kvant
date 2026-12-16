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
import com.davils.kvant.core.namespace.Namespace
import com.davils.kvant.core.watch.Watcher
import kotlinx.io.bytestring.ByteString

internal class NamespaceView(private val space: KeySpace, private val services: Services) : Namespace {
    override val configuration: ClientConfiguration get() = services.configuration
    override val prefix: ByteString get() = space.prefix
    override val kv: KeyValueStore = services.kv(space)
    override val watcher: Watcher = services.watcher(space)
    override val leases: Leases = services.leases(space)

    override fun namespaced(prefix: ByteString): Namespace = NamespaceView(space.nested(prefix), services)

    override fun toString(): String = "Namespace(prefix=<${space.prefix.size} bytes>)"
}
