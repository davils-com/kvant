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

package com.davils.kvant.core.watch

import kotlinx.coroutines.flow.Flow
import kotlinx.io.bytestring.ByteString

/**
 * Follows the changes of keys.
 *
 * A watch is a cold flow: each collection creates a watch on etcd and cancelling the collection cancels it. Watches of
 * one client share one stream unless they are isolated, and a watch whose stream breaks is created again on another
 * member, continuing after the last revision it delivered, so no change is lost or delivered twice. Every function is
 * safe to call from any number of coroutines at once.
 *
 * @since 1.0.0
 */
public interface Watcher {
    /**
     * Watches a key or, with [WatchBuilder.prefix], [WatchBuilder.fromKey] or [WatchBuilder.range], a range of keys.
     *
     * The flow fails with a [com.davils.kvant.core.failure.EtcdException] when etcd cancels the watch, such as with
     * [com.davils.kvant.core.failure.EtcdFailure.Compacted] when its revision was compacted, and when the client is
     * closed. A slow collector holds up the stream of the watch once the buffer of the client is full.
     *
     * @param key the key, or the start of the range.
     * @param configure the options of the watch.
     * @return the changes, in batches in the order of their revisions.
     * @since 1.0.0
     */
    public fun watch(key: ByteString, configure: WatchBuilder.() -> Unit = {}): Flow<WatchResponse>

    /**
     * Asks etcd for a notification of progress on every shared stream, so every watch learns the revision it has seen
     * everything up to.
     *
     * @throws com.davils.kvant.core.failure.EtcdException if the client is closed.
     * @since 1.0.0
     */
    public suspend fun requestProgress()
}
