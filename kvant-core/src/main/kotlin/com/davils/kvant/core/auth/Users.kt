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

/**
 * The users of etcd, reached through [Auth.users].
 *
 * Names are checked against [com.davils.kvant.core.Limits.MAX_NAME_LENGTH] before anything is sent, and a password is
 * only ever sent over TLS and never kept by the client. Every function is safe to call from any number of coroutines
 * at once and throws [com.davils.kvant.core.failure.EtcdException] when it fails.
 *
 * @since 1.0.0
 */
public interface Users {
    /**
     * Adds a user.
     *
     * @param name the name of the user.
     * @param password the password, or `null` for a user that can only authenticate by its client certificate.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun add(name: String, password: SecretText?)

    /**
     * Lists the roles of a user.
     *
     * @param name the name of the user.
     * @return the names of the roles.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun roles(name: String): List<String>

    /**
     * Lists the users.
     *
     * @return the names of the users.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun list(): List<String>

    /**
     * Deletes a user.
     *
     * @param name the name of the user.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun delete(name: String)

    /**
     * Changes the password of a user.
     *
     * @param name the name of the user.
     * @param password the new password.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun changePassword(name: String, password: SecretText)

    /**
     * Grants a role to a user.
     *
     * @param user the name of the user.
     * @param role the name of the role.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun grantRole(user: String, role: String)

    /**
     * Revokes a role from a user.
     *
     * @param user the name of the user.
     * @param role the name of the role.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun revokeRole(user: String, role: String)
}
