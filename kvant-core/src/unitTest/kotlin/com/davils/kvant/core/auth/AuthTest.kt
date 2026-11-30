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

package com.davils.kvant.core.auth

import com.davils.krypt.core.SecretText
import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.fixture.countOf
import com.davils.kvant.core.fixture.withEtcd
import com.davils.kvant.core.fixture.write
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.coroutineScope

private const val ROOT: String = "root"
private const val APP: String = "app"
private const val READER: String = "reader"
private const val RANGED: String = "ranged"
private const val APP_KEY: String = "/app/key"

class AuthTest : FunSpec({
    test("users, roles and permissions are managed and enforced") {
        withEtcd { etcd, admin ->
            admin.auth.users.add(ROOT, SecretText.of("rootpw"))
            admin.auth.roles.add(ROOT)
            admin.auth.users.grantRole(user = ROOT, role = ROOT)
            admin.auth.users.add(APP, SecretText.of("apppw"))
            admin.auth.users.add("cert", null)
            admin.auth.roles.add(READER)
            admin.auth.roles.grantPermission(READER, PermissionType.READ, "/app/".bytes) { prefix() }
            admin.auth.roles.grantPermission(READER, PermissionType.WRITE, "/app/w".bytes)
            admin.auth.users.grantRole(user = APP, role = READER)
            admin.auth.users.roles(APP) shouldContainExactly listOf(READER)
            admin.auth.users.list() shouldContainExactly listOf(APP, "cert", ROOT)
            admin.auth.roles.list() shouldContainExactly listOf(READER, ROOT)
            val permissions = admin.auth.roles.permissions(READER)
            permissions.first().type shouldBe PermissionType.READ
            permissions.first().toString() shouldContain "Permission"
            admin.kv.write(APP_KEY to "v")
            admin.auth.enable()
            admin.auth.status().isEnabled shouldBe true
            coroutineScope {
                etcd.client(this) { password(APP, SecretText.of("apppw")) }.use { app ->
                    app.kv.countOf(APP_KEY) shouldBe 1L
                    val denied = shouldThrow<EtcdException> { app.kv.write("/other" to "v") }
                    (denied.failure as EtcdFailure.Server).error shouldBe ServerError.PERMISSION_DENIED
                    etcd.faults.expireTokens()
                    app.kv.countOf(APP_KEY) shouldBe 1L
                }
                etcd.client(this) { password(APP, SecretText.of("wrong")) }.use { wrong ->
                    val failed = shouldThrow<EtcdException> { wrong.kv.countOf(APP_KEY) }
                    (failed.failure as EtcdFailure.Server).error shouldBe ServerError.AUTH_FAILED
                }
                etcd.client(this) { password(ROOT, SecretText.of("rootpw")) }.use { root ->
                    root.auth.roles.revokePermission(READER, "/app/w".bytes)
                    root.auth.users.revokeRole(user = APP, role = READER)
                    root.auth.users.changePassword(APP, SecretText.of("next"))
                    root.auth.roles.delete(READER)
                    root.auth.users.delete("cert")
                    root.auth.disable()
                    root.auth.status().isEnabled shouldBe false
                }
            }
        }
    }

    test("names that cannot be shown safely are refused before sending") {
        withEtcd { _, client ->
            val failure = shouldThrow<EtcdException> { client.auth.users.add("bad\u0000name", null) }
            failure.failure shouldBe EtcdFailure.Refused(ClientViolationCodes.INVALID_NAME)
            val empty = shouldThrow<EtcdException> {
                client.auth.roles.grantPermission(
                    "r",
                    PermissionType.READWRITE,
                    "".bytes,
                )
            }
            empty.failure shouldBe EtcdFailure.Refused(ClientViolationCodes.INVALID_REQUEST)
            client.auth.roles.add(RANGED)
            client.auth.roles.grantPermission(RANGED, PermissionType.READWRITE, "/a".bytes) { range("/b".bytes) }
            client.auth.roles.grantPermission(RANGED, PermissionType.READ, "/c".bytes) { fromKey() }
            client.auth.roles
                .permissions(RANGED)
                .size shouldBe 2
            val enable = shouldThrow<EtcdException> { client.auth.enable() }
            (enable.failure as EtcdFailure.Server).error shouldBe ServerError.ROOT_USER_NOT_EXIST
        }
    }
})
