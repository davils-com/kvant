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

@file:OptIn(DavilsInternal::class)

package com.davils.kvant.core

import com.davils.knot.failure.FailureOrigin
import com.davils.knot.failure.UnexpectedFailure
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.kheck.LogLevel
import com.davils.kvant.core.fixture.DEFECT
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.fixture.defective
import com.davils.kvant.core.fixture.recordOf
import com.davils.kvant.core.fixture.recordingFailures
import com.davils.kvant.core.fixture.textOf
import com.davils.kvant.core.fixture.withEtcd
import com.davils.kvant.core.protocol.schema.LeaseService
import com.davils.kvant.core.protocol.schema.WatchService
import com.davils.kvant.testing.RecordingLogger
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlin.time.Duration.Companion.seconds

private val WATCH: String = WatchService.WATCH.fullName
private val KEEP_ALIVE: String = LeaseService.LEASE_KEEP_ALIVE.fullName
private const val UNEXPECTED: String = "A background loop of the client failed unexpectedly"

class BackgroundFailuresTest : FunSpec({
    context("a defect in a background loop, which starts again for the next watch or keepalive,") {
        test("of the watch stream goes to the failure handler and the log and fails the watches") {
            val logger = RecordingLogger()
            val seen = CompletableDeferred<UnexpectedFailure>()
            coroutineScope {
                recordingFailures(seen).use { handler ->
                    withEtcd(configure = {
                        this.logger = logger
                        failures = handler
                        defective(WATCH)
                    }) { _, client ->
                        val failure = shouldThrow<IllegalStateException> { client.watcher.watch("/d".bytes).first() }
                        failure.message shouldBe DEFECT
                        val reported = seen.await()
                        reported.origin shouldBe FailureOrigin.Component(kind = "etcd-watch", name = "etcd")
                        reported.cause.message shouldBe DEFECT
                        val logged = logger.recordOf(UNEXPECTED)
                        logged.level shouldBe LogLevel.Error
                        logged.textOf("loop") shouldBe "watch"
                        logged.event.cause?.message shouldBe DEFECT
                        val again = shouldThrow<IllegalStateException> { client.watcher.watch("/d".bytes).first() }
                        again.message shouldBe DEFECT
                    }
                }
            }
        }

        test("of the keepalive of leases goes to the failure handler and fails the keepalives") {
            val seen = CompletableDeferred<UnexpectedFailure>()
            coroutineScope {
                recordingFailures(seen).use { handler ->
                    withEtcd(configure = {
                        failures = handler
                        defective(KEEP_ALIVE)
                    }) { _, client ->
                        val lease = client.leases.grant(3.seconds)
                        val failure = shouldThrow<IllegalStateException> { client.leases.keepAlive(lease.id).first() }
                        failure.message shouldBe DEFECT
                        seen.await().origin shouldBe FailureOrigin.Component(
                            kind = "etcd-lease-keepalive",
                            name = "etcd",
                        )
                        val again = shouldThrow<IllegalStateException> { client.leases.keepAlive(lease.id).first() }
                        again.message shouldBe DEFECT
                    }
                }
            }
        }

        test("is only logged when no failure handler is set") {
            val logger = RecordingLogger()
            withEtcd(configure = {
                this.logger = logger
                defective(WATCH)
            }) { _, client ->
                shouldThrow<IllegalStateException> { client.watcher.watch("/d".bytes).first() }
                logger.recordOf(UNEXPECTED).textOf("client") shouldBe "etcd"
            }
        }
    }
})
