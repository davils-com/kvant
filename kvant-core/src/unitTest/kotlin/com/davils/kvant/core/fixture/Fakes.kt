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

package com.davils.kvant.core.fixture

import com.davils.kvant.core.EtcdClient
import com.davils.kvant.core.config.ClientConfigurationBuilder
import com.davils.kvant.testing.TestEtcd
import com.davils.kvant.testing.TestEtcdBuilder
import com.davils.kvant.testing.testEtcd
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.seconds

private val TEST_TIMEOUT = 20.seconds

suspend fun withEtcd(
    options: TestEtcdBuilder.() -> Unit = {},
    configure: ClientConfigurationBuilder.() -> Unit = {},
    block: suspend CoroutineScope.(TestEtcd, EtcdClient) -> Unit,
) {
    testEtcd(options).use { etcd ->
        coroutineScope {
            etcd.client(this, configure = configure).use { client -> withTimeout(TEST_TIMEOUT) { block(etcd, client) } }
        }
    }
}

suspend fun withClient(
    configure: ClientConfigurationBuilder.() -> Unit = {},
    block: suspend CoroutineScope.(EtcdClient) -> Unit,
) {
    withEtcd(configure = configure) { _, client -> block(client) }
}
