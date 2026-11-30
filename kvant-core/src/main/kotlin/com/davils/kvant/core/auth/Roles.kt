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

import kotlinx.io.bytestring.ByteString

/**
 * The roles of etcd and their permissions, reached through [Auth.roles].
 *
 * Names are checked against [com.davils.kvant.core.Limits.MAX_NAME_LENGTH] before anything is sent. Every function is
 * safe to call from any number of coroutines at once and throws [com.davils.kvant.core.failure.EtcdException] when it
 * fails.
 *
 * @since 1.0.0
 */
public interface Roles {
    /**
     * Adds a role.
     *
     * @param name the name of the role.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun add(name: String)

    /**
     * Lists the permissions of a role.
     *
     * @param name the name of the role.
     * @return the permissions.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun permissions(name: String): List<Permission>

    /**
     * Lists the roles.
     *
     * @return the names of the roles.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun list(): List<String>

    /**
     * Deletes a role.
     *
     * @param name the name of the role.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun delete(name: String)

    /**
     * Grants a role a permission on a key or a range of keys.
     *
     * @param role the name of the role.
     * @param type what the permission allows.
     * @param key the key, or the start of the range.
     * @param configure which keys the permission covers.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun grantPermission(
        role: String,
        type: PermissionType,
        key: ByteString,
        configure: PermissionBuilder.() -> Unit = {},
    )

    /**
     * Revokes the permission of a role on a key or a range of keys.
     *
     * @param role the name of the role.
     * @param key the key, or the start of the range.
     * @param configure which keys the permission covers.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun revokePermission(role: String, key: ByteString, configure: PermissionBuilder.() -> Unit = {})
}
