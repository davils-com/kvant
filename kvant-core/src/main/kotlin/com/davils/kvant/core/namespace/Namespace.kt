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

package com.davils.kvant.core.namespace

import com.davils.kvant.core.config.ClientConfiguration
import com.davils.kvant.core.kv.KeyValueStore
import com.davils.kvant.core.lease.Leases
import com.davils.kvant.core.watch.Watcher
import kotlinx.io.bytestring.ByteString

/**
 * A view of the store under a prefix: every key that goes in gets the prefix and every key that comes out loses it,
 * ranges included, so code in a namespace sees only the keys of the namespace and cannot reach the others.
 *
 * A range that ends at the end of all keys, such as [com.davils.kvant.core.kv.GetBuilder.fromKey] or an empty prefix,
 * ends at the end of the namespace instead. Leases are not namespaced, but the keys a lease names are. A namespace
 * shares the connections of its client and is safe to use from any number of coroutines at once.
 *
 * @since 1.0.0
 */
public interface Namespace {
    /**
     * The configuration of the client this namespace belongs to, whose [ClientConfiguration.logger] and
     * [ClientConfiguration.failures] the coordination built on the namespace uses as well.
     *
     * @since 2.0.0
     */
    public val configuration: ClientConfiguration

    /**
     * The full prefix of this namespace, the prefixes of every enclosing namespace included.
     *
     * @since 1.0.0
     */
    public val prefix: ByteString

    /**
     * The key-value store of the namespace.
     *
     * @since 1.0.0
     */
    public val kv: KeyValueStore

    /**
     * The watches of the namespace.
     *
     * @since 1.0.0
     */
    public val watcher: Watcher

    /**
     * The leases; [LeaseTimeToLive][com.davils.kvant.core.lease.LeaseTimeToLive] lists only the keys of the
     * namespace, without its prefix.
     *
     * @since 1.0.0
     */
    public val leases: Leases

    /**
     * Opens a namespace inside this one.
     *
     * @param prefix the prefix inside this namespace.
     * @return the nested namespace, whose prefix is this prefix followed by [prefix].
     * @since 1.0.0
     */
    public fun namespaced(prefix: ByteString): Namespace
}
