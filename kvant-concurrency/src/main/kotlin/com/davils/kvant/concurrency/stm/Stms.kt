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

package com.davils.kvant.concurrency.stm

import com.davils.kvant.concurrency.CoordinationException
import com.davils.kvant.concurrency.CoordinationFailure
import com.davils.kvant.core.namespace.Namespace

/**
 * Runs [block] as a transaction of software transactional memory: its reads and writes apply together, or the
 * block runs again on the current state, as etcd's `concurrency.NewSTM` does it.
 *
 * The block may run several times, so it must not have effects beyond its reads and writes.
 *
 * @param T what the block returns.
 * @receiver the client or namespace the keys live in.
 * @param configure configures the transaction.
 * @param block reads and writes keys and returns the result.
 * @return what the block returned in the attempt that committed.
 * @throws com.davils.kore.core.validation.report.ValidationException if the configuration is invalid.
 * @throws CoordinationException with [CoordinationFailure.AttemptsExhausted] if every attempt met a conflict.
 * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
 * @since 1.0.0
 */
public suspend fun <T> Namespace.stm(configure: StmBuilder.() -> Unit = {}, block: suspend StmTransaction.() -> T): T {
    val builder = StmBuilder()
    builder.configure()
    val settings = builder.build()
    repeat(settings.maxAttempts) {
        val attempt = StmAttempt(this, settings.isolation)
        attempt.prefetched(settings.prefetched)
        val result = attempt.block()
        if (attempt.committed()) return result
    }
    throw CoordinationException(CoordinationFailure.AttemptsExhausted)
}
