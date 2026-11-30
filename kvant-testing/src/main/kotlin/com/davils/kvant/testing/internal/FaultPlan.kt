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

package com.davils.kvant.testing.internal

import io.grpc.Status

internal class FaultPlan {
    private val planned: MutableList<PlannedFailure> = mutableListOf()

    @Synchronized
    fun add(failure: PlannedFailure) {
        planned += failure
    }

    @Synchronized
    fun next(method: String): Status? {
        val match = planned.firstOrNull { failure -> failure.method == null || failure.method == method } ?: return null
        match.remaining -= 1
        if (match.remaining <= 0) planned -= match
        return match.status
    }

    @Synchronized
    fun clear() {
        planned.clear()
    }
}
