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

package com.davils.kvant.shutdown

import com.davils.knot.shutdown.ShutdownPhase
import com.davils.knot.shutdown.shutdown
import com.davils.kvant.concurrency.session
import com.davils.kvant.testing.testEtcd
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.coroutineScope

class EtcdShutdownsTest : FunSpec({
    test("a session is closed in the stop phase and the client is shut down in the release phase") {
        testEtcd().use { etcd ->
            coroutineScope {
                val client = etcd.client(this)
                val owner = client.session(this)
                val report = shutdown(this) {
                    session(owner)
                    etcdClient(client)
                }.initiate()
                report.isClean shouldBe true
                report.tasks.map { task -> task.phase } shouldContainExactly listOf(
                    ShutdownPhase.Stop,
                    ShutdownPhase.Release,
                )
                report.tasks.map { task -> task.name.toString() } shouldContainExactly listOf(
                    "etcd-session",
                    "etcd-client",
                )
                owner.isDone shouldBe true
                client.isClosed shouldBe true
            }
        }
    }

    test("the tasks may be named") {
        testEtcd().use { etcd ->
            coroutineScope {
                etcd.client(this).use { client ->
                    val owner = client.session(this)
                    val report = shutdown(this) {
                        session(owner, name = "locks")
                        etcdClient(client, name = "config-store")
                    }.initiate()
                    report.tasks.map { task -> task.name.toString() } shouldContainExactly listOf(
                        "locks",
                        "config-store",
                    )
                }
            }
        }
    }
})
