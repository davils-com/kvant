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

package com.davils.kvant.testing

import com.davils.kvant.testing.conformance.ConformanceCase
import com.davils.kvant.testing.conformance.conformanceCases
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.coroutineScope

private const val PREFIX: String = "/conformance/"

class ConformanceTest : FunSpec({
    context("the etcd in memory conforms to etcd") {
        withData(nameFn = ConformanceCase::name, conformanceCases()) { case ->
            testEtcd().use { etcd ->
                coroutineScope { etcd.client(this).use { client -> case.run(client, PREFIX) } }
            }
        }
    }

    test("every case runs on one etcd after another") {
        testEtcd { members = 3 }.use { etcd ->
            coroutineScope {
                etcd.client(this).use { client ->
                    conformanceCases().forEachIndexed { index, case -> case.run(client, "$PREFIX$index/") }
                }
            }
        }
    }

    test("a case is shown by its name") {
        val first = conformanceCases().first()
        first.toString() shouldContain "ConformanceCase(name="
    }
})
