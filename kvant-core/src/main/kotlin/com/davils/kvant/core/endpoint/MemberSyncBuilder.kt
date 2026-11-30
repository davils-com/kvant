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

package com.davils.kvant.core.endpoint

import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder
import kotlin.time.Duration

/**
 * The builder of a [MemberSync], used by [DiscoveryBuilder.memberSync].
 *
 * A builder is not thread-safe. Once it was evaluated, every change throws an [IllegalStateException].
 *
 * @since 1.0.0
 */
@DavilsDsl
public class MemberSyncBuilder internal constructor() : ValidatingBuilder<MemberSync>() {
    override val subject: String get() = "member sync"

    /**
     * See [MemberSync.interval]; [MemberSync.DEFAULT_INTERVAL] unless it is set.
     *
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public var interval: Duration = MemberSync.DEFAULT_INTERVAL
        set(value) {
            checkOpen()
            field = value
        }

    override fun assemble(): MemberSync = MemberSync(this)
}
