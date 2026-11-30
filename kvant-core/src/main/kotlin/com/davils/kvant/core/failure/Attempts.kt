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

package com.davils.kvant.core.failure

import com.davils.kore.core.outcome.Outcome

/**
 * Runs a block of kvant calls and returns its failure as a value instead of throwing it, such as
 * `attempt { client.kv.get(key) }`.
 *
 * Only an [EtcdException] becomes a failure; every other exception, a cancellation included, passes unchanged.
 *
 * @param T the type of the result of the block.
 * @param block the calls to run.
 * @return the result of the block, or the failure of the [EtcdException] it threw.
 * @since 1.0.0
 */
public suspend fun <T> attempt(block: suspend () -> T): Outcome<T, EtcdFailure> {
    val result = try {
        block()
    } catch (failure: EtcdException) {
        return Outcome.Failure(failure.failure)
    }
    return Outcome.Success(result)
}
