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

package com.davils.kvant.core.internal.transport

import com.davils.kontinuity.circuitbreaker.CircuitBreakerPermit

internal class Attempt(
    val node: Node,
    private val permit: CircuitBreakerPermit?,
    private val observe: (settle: () -> Unit) -> Unit = { settle -> settle() },
) {
    fun succeeded() {
        val settled = permit ?: return
        observe { settled.onSuccess() }
    }

    fun failed(cause: Throwable) {
        val settled = permit ?: return
        observe { settled.onFailure(cause) }
    }

    fun settled(isFault: Boolean, cause: Throwable) {
        if (isFault) return failed(cause)
        succeeded()
    }

    fun released() {
        permit?.release()
    }
}
