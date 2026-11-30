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

package com.davils.kvant.testing.internal

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.schema.PermissionMessage
import kotlinx.io.bytestring.ByteString

private const val ROOT: String = "root"
private const val READ: Long = 0L
private const val WRITE: Long = 1L

internal class FakeAuth {
    private val passwords: MutableMap<String, String?> = mutableMapOf()
    private val grants: MutableMap<String, MutableSet<String>> = mutableMapOf()
    private val tokens: MutableMap<String, String> = mutableMapOf()
    private var issued: Long = 0L

    val roles: MutableMap<String, MutableList<Message>> = mutableMapOf()

    var isEnabled: Boolean = false
        private set

    var revision: Long = 1L
        private set

    val users: List<String> get() = passwords.keys.sorted()

    fun enable() {
        if (!passwords.containsKey(ROOT)) throw FakeFailure.of(ServerError.ROOT_USER_NOT_EXIST)
        if (ROOT !in grants[ROOT].orEmpty()) throw FakeFailure.of(ServerError.ROOT_ROLE_NOT_EXIST)
        isEnabled = true
        changed()
    }

    fun disable() {
        isEnabled = false
        changed()
    }

    fun authenticate(user: String, password: String): String {
        if (!isEnabled) throw FakeFailure.of(ServerError.AUTH_NOT_ENABLED)
        val known = passwords[user]
        if (known == null || known != password) throw FakeFailure.of(ServerError.AUTH_FAILED)
        issued += 1
        val token = "token.$issued"
        tokens[token] = user
        return token
    }

    fun expireTokens() {
        tokens.clear()
    }

    fun addUser(name: String, password: String?) {
        if (name.isEmpty()) throw FakeFailure.of(ServerError.USER_EMPTY)
        if (passwords.containsKey(name)) throw FakeFailure.of(ServerError.USER_ALREADY_EXISTS)
        passwords[name] = password
        grants[name] = mutableSetOf()
        changed()
    }

    fun deleteUser(name: String) {
        known(name)
        passwords -= name
        grants -= name
        changed()
    }

    fun changePassword(name: String, password: String) {
        known(name)
        passwords[name] = password
        changed()
    }

    fun rolesOf(name: String): List<String> = known(name).sorted()

    fun grantRole(user: String, role: String) {
        if (!roles.containsKey(role)) throw FakeFailure.of(ServerError.ROLE_NOT_FOUND)
        known(user) += role
        changed()
    }

    fun revokeRole(user: String, role: String) {
        if (!known(user).remove(role)) throw FakeFailure.of(ServerError.ROLE_NOT_GRANTED)
        changed()
    }

    fun addRole(name: String) {
        if (name.isEmpty()) throw FakeFailure.of(ServerError.ROLE_EMPTY)
        if (roles.containsKey(name)) throw FakeFailure.of(ServerError.ROLE_ALREADY_EXISTS)
        roles[name] = mutableListOf()
        changed()
    }

    fun deleteRole(name: String) {
        roles.remove(name) ?: throw FakeFailure.of(ServerError.ROLE_NOT_FOUND)
        grants.values.forEach { granted -> granted -= name }
        changed()
    }

    fun permissionsOf(name: String): List<Message> = roles[name]?.toList() ?: throw FakeFailure.of(
        ServerError.ROLE_NOT_FOUND,
    )

    fun grantPermission(name: String, permission: Message) {
        val permissions = roles[name] ?: throw FakeFailure.of(ServerError.ROLE_NOT_FOUND)
        permissions += permission
        changed()
    }

    fun revokePermission(name: String, key: ByteString, end: ByteString) {
        val permissions = roles[name] ?: throw FakeFailure.of(ServerError.ROLE_NOT_FOUND)
        val isRemoved = permissions.removeAll { permission ->
            permission.bytes(
                PermissionMessage.KEY,
            ) == key &&
                permission.bytes(PermissionMessage.RANGE_END) == end
        }
        if (!isRemoved) throw FakeFailure.of(ServerError.PERMISSION_NOT_GRANTED)
        changed()
    }

    fun userOf(caller: Caller): String? {
        if (!isEnabled) return null
        val token = caller.token ?: throw FakeFailure.of(ServerError.USER_EMPTY)
        return tokens[token] ?: throw FakeFailure.of(ServerError.INVALID_AUTH_TOKEN)
    }

    fun check(caller: Caller, key: ByteString, end: ByteString, isWrite: Boolean) {
        val user = userOf(caller) ?: return
        if (ROOT in grants[user].orEmpty()) return
        val wanted = WRITE.takeIf { isWrite } ?: READ
        val permissions = grants[user].orEmpty().flatMap { role -> roles[role].orEmpty() }
        val isAllowed = permissions.any { permission ->
            covers(
                permission = permission,
                key = key,
                end = end,
                wanted = wanted,
            )
        }
        if (!isAllowed) throw FakeFailure.of(ServerError.PERMISSION_DENIED)
    }

    fun checkAdmin(caller: Caller) {
        val user = userOf(caller) ?: return
        if (ROOT !in grants[user].orEmpty()) throw FakeFailure.of(ServerError.PERMISSION_DENIED)
    }

    private fun covers(permission: Message, key: ByteString, end: ByteString, wanted: Long): Boolean {
        val type = permission.long(PermissionMessage.PERM_TYPE)
        val isTypeAllowed = type == wanted || type == 2L
        val start = permission.bytes(PermissionMessage.KEY)
        val limit = permission.bytes(PermissionMessage.RANGE_END)
        val isStartCovered = Keys.inRange(key = key, start = start, end = limit) || key == start
        val isBelowLimit = limit.size > 0 && Keys.compare(left = end, right = limit) <= 0
        val isEndCovered = end.size == 0 || isBelowLimit || limit == ByteString(byteArrayOf(0))
        return isTypeAllowed && isStartCovered && isEndCovered
    }

    private fun known(name: String): MutableSet<String> = grants[name] ?: throw FakeFailure.of(
        ServerError.USER_NOT_FOUND,
    )

    private fun changed() {
        revision += 1
    }
}
