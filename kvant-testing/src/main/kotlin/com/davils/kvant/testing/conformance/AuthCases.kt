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

package com.davils.kvant.testing.conformance

import com.davils.krypt.core.SecretText
import com.davils.kvant.core.auth.Permission
import com.davils.kvant.core.auth.PermissionType

internal val AUTH_CASES: List<ConformanceCase> = listOf(
    ConformanceCase("users and roles keep their grants until they are revoked") {
        val users = client.auth.users
        val roles = client.auth.roles
        val user = "user-$tag"
        val role = "role-$tag"
        roles.add(role)
        roles.grantPermission(role = role, type = PermissionType.READWRITE, key = space.prefix) { prefix() }
        users.add(user, SecretText.of("password-$tag"))
        users.grantRole(user = user, role = role)
        expectEqual(actual = users.roles(user), expected = listOf(role), what = "the roles of the user")
        expect(isMet = user in users.list(), what = "the user to be listed")
        expect(isMet = role in roles.list(), what = "the role to be listed")
        val permissions = roles.permissions(role)
        expectEqual(
            actual = permissions.map(Permission::type),
            expected = listOf(PermissionType.READWRITE),
            what = "the permissions of the role",
        )
        expectEqual(actual = permissions.map(Permission::key), expected = listOf(space.prefix), what = "the keys")
        users.changePassword(user, SecretText.of("changed-$tag"))
        users.revokeRole(user = user, role = role)
        roles.revokePermission(role = role, key = space.prefix) { prefix() }
        expect(isMet = roles.permissions(role).isEmpty(), what = "a role without permissions")
        users.delete(user)
        roles.delete(role)
        expectEqual(actual = user in users.list(), expected = false, what = "the listing of a deleted user")
        expectEqual(actual = role in roles.list(), expected = false, what = "the listing of a deleted role")
        expectEqual(actual = client.auth.status().isEnabled, expected = false, what = "the state of authentication")
    },
)
