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

package com.davils.kvant.core

import com.davils.kvant.core.fixture.VERSIONS
import com.davils.kvant.core.fixture.etcdCluster
import com.davils.kvant.testing.conformance.conformanceCases
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import kotlinx.coroutines.coroutineScope

class ConformanceIntegrationTest : FunSpec({
    withData(nameFn = { version -> "etcd $version" }, VERSIONS) { version ->
        etcdCluster(version).use { cluster ->
            val indexed = conformanceCases().withIndex()
            withData(nameFn = { (_, case) -> case.name }, indexed.toList()) { (index, case) ->
                coroutineScope { cluster.client(this).use { client -> case.run(client, "/conformance/$index/") } }
            }
        }
    }
})
