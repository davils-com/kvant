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

package com.davils.kvant.testing.fixture

import com.davils.krypt.core.SecretText
import com.davils.kvant.core.EtcdClient
import com.davils.kvant.core.config.ClientConfigurationBuilder
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.testing.TestEtcd
import com.davils.kvant.testing.TestEtcdBuilder
import com.davils.kvant.testing.testEtcd
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.seconds

private val TEST_TIMEOUT = 30.seconds

const val ROOT: String = "root"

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

suspend fun TestEtcd.withUser(
    scope: CoroutineScope,
    user: String,
    password: String = user,
    block: suspend (EtcdClient) -> Unit,
) {
    client(scope) { password(user, SecretText.of(password)) }.use { client -> block(client) }
}

suspend fun EtcdClient.enableRoot() {
    auth.users.add(ROOT, SecretText.of(ROOT))
    auth.roles.add(ROOT)
    auth.users.grantRole(user = ROOT, role = ROOT)
    auth.enable()
}

suspend fun failureOf(block: suspend () -> Unit): EtcdFailure = shouldThrow<EtcdException> { block() }.failure

suspend fun refusedWith(error: ServerError, block: suspend () -> Unit) {
    (failureOf(block) as? EtcdFailure.Server)?.error shouldBe error
}
