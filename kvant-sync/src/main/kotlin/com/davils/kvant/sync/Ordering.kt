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

package com.davils.kvant.sync

import com.davils.kvant.core.kv.KeyValueStore

/**
 * Guards this store against answers that go back in time, as etcd's `ordering.KV` does: every answer raises the
 * newest revision seen, and a read that answers with an older revision runs again, until it fails with
 * [OrderViolationException].
 *
 * Listings read their pages at one revision and pass through unguarded.
 *
 * @receiver the store to guard, such as `client.kv`.
 * @param configure configures the guard.
 * @return the guarded store, which shares the newest revision seen among all its callers.
 * @throws com.davils.kore.core.validation.report.ValidationException if the configuration is invalid.
 * @since 1.0.0
 */
public fun KeyValueStore.ordered(configure: OrderingBuilder.() -> Unit = {}): KeyValueStore {
    val builder = OrderingBuilder()
    builder.configure()
    return OrderedStore(this, builder.build())
}
