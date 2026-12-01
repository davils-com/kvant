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

import com.davils.kontinuity.circuitbreaker.CircuitBreaker
import com.davils.kontinuity.circuitbreaker.CircuitState
import com.davils.kontinuity.circuitbreaker.circuitBreaker
import com.davils.kore.core.random.SecureEntropy
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.endpoint.EndpointSelection
import io.grpc.ManagedChannel
import io.grpc.inprocess.InProcessChannelBuilder
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.seconds

private val known: Endpoint = Endpoint.parse("http://etcd-0:2379")
private val unknown: Endpoint = Endpoint.parse("http://etcd-9:2379")

private fun poolOf(breaker: () -> CircuitBreaker?): EndpointPool = EndpointPool(
    PoolSettings(
        opener = { endpoint -> InProcessChannelBuilder.forName(endpoint.authority).build() },
        breaker = breaker,
        gate = { _, _ -> null },
        selection = EndpointSelection.ROUND_ROBIN,
        entropy = SecureEntropy,
        gateTimeout = 5.seconds,
    ),
)

private fun EndpointPool.released() {
    close().forEach(ManagedChannel::shutdownNow)
}

class EndpointPoolTest : FunSpec({
    context("a fault of a member") {
        test("leaves the pool alone when it names an endpoint the pool does not hold") {
            val pool = poolOf { null }
            pool.replace(listOf(known))
            pool.fault(unknown, IllegalStateException("hung"))
            pool.all.single().isSuspect shouldBe false
            pool.released()
        }

        test("suspects the member even when its circuit breaker is already open") {
            val breaker = circuitBreaker("member")
            breaker.transitionTo(CircuitState.ForcedOpen)
            val pool = poolOf { breaker }
            pool.replace(listOf(known))
            pool.fault(known, IllegalStateException("hung"))
            pool.all.single().isSuspect shouldBe true
            breaker.state shouldBe CircuitState.ForcedOpen
            pool.released()
        }
    }
})
