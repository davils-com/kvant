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

import com.davils.krypt.core.SecretText
import com.davils.kvant.core.auth.PermissionType
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.testing.fixture.ROOT
import com.davils.kvant.testing.fixture.bytes
import com.davils.kvant.testing.fixture.countOf
import com.davils.kvant.testing.fixture.enableRoot
import com.davils.kvant.testing.fixture.failureOf
import com.davils.kvant.testing.fixture.refusedWith
import com.davils.kvant.testing.fixture.valueOf
import com.davils.kvant.testing.fixture.withEtcd
import com.davils.kvant.testing.fixture.withUser
import com.davils.kvant.testing.fixture.write
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlin.time.Duration.Companion.seconds

private const val USER: String = "user"
private const val READER: String = "reader"
private const val WRITER: String = "writer"
private const val ANYTHING: String = "anything"

class AuthTest : FunSpec({
    context("enabling authentication") {
        test("needs a root user with the root role") {
            withEtcd { _, admin ->
                refusedWith(ServerError.ROOT_USER_NOT_EXIST) { admin.auth.enable() }
                admin.auth.users.add(ROOT, SecretText.of(ROOT))
                refusedWith(ServerError.ROOT_ROLE_NOT_EXIST) { admin.auth.enable() }
                admin.auth.roles.add(ROOT)
                admin.auth.users.grantRole(user = ROOT, role = ROOT)
                admin.auth.enable()
                refusedWith(ServerError.USER_EMPTY) { admin.countOf("/k") }
            }
        }

        test("lets root work and disable it again") {
            withEtcd { etcd, admin ->
                admin.enableRoot()
                etcd.withUser(this, ROOT) { root ->
                    root.write("/k" to "1")
                    root.auth.status().isEnabled shouldBe true
                    root.auth.disable()
                }
                admin.valueOf("/k") shouldBe "1"
            }
        }

        test("refuses a wrong password and a password while it is disabled") {
            withEtcd { etcd, admin ->
                etcd.withUser(this, ROOT) { early -> refusedWith(ServerError.AUTH_NOT_ENABLED) { early.countOf("/k") } }
                admin.enableRoot()
                etcd.withUser(this, ROOT, password = "wrong") { intruder ->
                    refusedWith(ServerError.AUTH_FAILED) { intruder.countOf("/k") }
                }
                etcd.withUser(this, "nobody") { stranger ->
                    refusedWith(ServerError.AUTH_FAILED) { stranger.countOf("/k") }
                }
            }
        }
    }

    context("a user") {
        test("reads and writes only where the permissions of its roles reach") {
            withEtcd { etcd, admin ->
                val roles = admin.auth.roles
                roles.add(READER)
                roles.grantPermission(role = READER, type = PermissionType.READ, key = "/r/".bytes) { prefix() }
                roles.add(WRITER)
                roles.grantPermission(role = WRITER, type = PermissionType.WRITE, key = "/w".bytes)
                roles.add(ANYTHING)
                roles.grantPermission(role = ANYTHING, type = PermissionType.READWRITE, key = "/z".bytes) { fromKey() }
                admin.auth.users.add(USER, SecretText.of(USER))
                listOf(
                    READER,
                    WRITER,
                    ANYTHING,
                ).forEach { role -> admin.auth.users.grantRole(user = USER, role = role) }
                admin.enableRoot()
                etcd.withUser(this, USER) { user ->
                    user.countOf("/r/") shouldBe 0L
                    refusedWith(ServerError.PERMISSION_DENIED) { user.write("/r/x" to "1") }
                    user.write("/w" to "1")
                    refusedWith(ServerError.PERMISSION_DENIED) { user.valueOf("/w") }
                    user.write("/zz" to "1")
                    user.valueOf("/zz") shouldBe "1"
                    refusedWith(ServerError.PERMISSION_DENIED) { user.valueOf("/a") }
                    refusedWith(ServerError.PERMISSION_DENIED) { user.auth.users.list() }
                    val watch = user.watcher.watch("/a".bytes)
                    (failureOf { watch.first() } as EtcdFailure.Server).error shouldBe ServerError.PERMISSION_DENIED
                }
            }
        }

        test("with one key may read that key but no range from it") {
            withEtcd { etcd, admin ->
                admin.auth.roles.add(READER)
                admin.auth.roles.grantPermission(role = READER, type = PermissionType.READ, key = "/one".bytes)
                admin.auth.users.add(USER, SecretText.of(USER))
                admin.auth.users.grantRole(user = USER, role = READER)
                admin.enableRoot()
                etcd.withUser(this, USER) { user ->
                    user.valueOf("/one") shouldBe null
                    refusedWith(ServerError.PERMISSION_DENIED) { user.countOf("/one") }
                }
            }
        }

        test("that is deleted loses its token") {
            withEtcd { etcd, admin ->
                admin.auth.users.add(USER, SecretText.of(USER))
                admin.enableRoot()
                etcd.withUser(this, USER) { user ->
                    refusedWith(ServerError.PERMISSION_DENIED) { user.valueOf("/k") }
                    etcd.withUser(this, ROOT) { root -> root.auth.users.delete(USER) }
                    refusedWith(ServerError.AUTH_FAILED) { user.valueOf("/k") }
                }
            }
        }

        test("gets a new token when its token expired") {
            withEtcd { etcd, admin ->
                admin.enableRoot()
                etcd.withUser(this, ROOT) { root ->
                    root.write("/k" to "1")
                    etcd.faults.expireTokens()
                    root.valueOf("/k") shouldBe "1"
                    etcd.faults.expireTokens()
                    val lease = root.leases.grant(3.seconds)
                    etcd.faults.expireTokens()
                    val renewals = root.leases.keepAlive(lease.id)
                    renewals.take(1).toList().size shouldBe 1
                    etcd.faults.expireTokens()
                    val revision = root.write("/k" to "2")
                    val watched = root.watcher.watch("/k".bytes) { startRevision = revision }
                    watched.first().events.size shouldBe 1
                }
            }
        }
    }

    context("users and roles") {
        test("refuse what does not exist and what exists already") {
            withEtcd { _, admin ->
                val users = admin.auth.users
                val roles = admin.auth.roles
                users.add(USER, password = null)
                roles.add(READER)
                refusedWith(ServerError.USER_ALREADY_EXISTS) { users.add(USER, password = null) }
                refusedWith(ServerError.ROLE_ALREADY_EXISTS) { roles.add(READER) }
                refusedWith(ServerError.ROLE_NOT_FOUND) { users.grantRole(user = USER, role = WRITER) }
                refusedWith(ServerError.ROLE_NOT_GRANTED) { users.revokeRole(user = USER, role = READER) }
                refusedWith(ServerError.USER_NOT_FOUND) { users.roles("ghost") }
                refusedWith(ServerError.ROLE_NOT_FOUND) { roles.permissions(WRITER) }
                refusedWith(ServerError.ROLE_NOT_FOUND) { roles.delete(WRITER) }
                refusedWith(ServerError.ROLE_NOT_FOUND) {
                    roles.grantPermission(role = WRITER, type = PermissionType.READ, key = "/k".bytes)
                }
                refusedWith(ServerError.ROLE_NOT_FOUND) { roles.revokePermission(role = WRITER, key = "/k".bytes) }
                refusedWith(
                    ServerError.PERMISSION_NOT_GRANTED,
                ) { roles.revokePermission(role = READER, key = "/k".bytes) }
                roles.grantPermission(role = READER, type = PermissionType.READ, key = "/k".bytes)
                refusedWith(ServerError.PERMISSION_NOT_GRANTED) {
                    roles.revokePermission(role = READER, key = "/k".bytes) { prefix() }
                }
                users.delete(USER)
                refusedWith(ServerError.USER_NOT_FOUND) { users.delete(USER) }
            }
        }
    }
})
