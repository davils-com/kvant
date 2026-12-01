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

import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

internal class Liveness(private val timeSource: TimeSource = TimeSource.Monotonic) {
    @Volatile
    private var waiting: TimeMark? = null

    @Volatile
    private var heard: TimeMark = timeSource.markNow()

    fun asked() {
        if (waiting == null) waiting = timeSource.markNow()
    }

    fun heard() {
        waiting = null
        heard = timeSource.markNow()
    }

    fun isQuiet(limit: Duration): Boolean = heard.elapsedNow() >= limit

    fun isStalled(limit: Duration): Boolean {
        val since = waiting ?: return false
        return since.elapsedNow() >= limit
    }
}
