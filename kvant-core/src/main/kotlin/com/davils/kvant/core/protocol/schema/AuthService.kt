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

package com.davils.kvant.core.protocol.schema

import com.davils.kore.core.annotation.DavilsGenerated
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.protocol.Rpc
import com.davils.kvant.core.protocol.RpcKind

/**
 * The methods of the gRPC service `etcdserverpb.Auth` of etcd.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object AuthService {
    private const val SERVICE: String = "etcdserverpb.Auth"

    /**
     * The method `etcdserverpb.Auth/AuthEnable`: AuthEnable enables authentication.
     *
     * @since 1.0.0
     */
    public val AUTH_ENABLE: Rpc = Rpc(
        service = SERVICE,
        method = "AuthEnable",
        kind = RpcKind.UNARY,
        request = AuthEnableRequestMessage,
        response = AuthEnableResponseMessage,
    )

    /**
     * The method `etcdserverpb.Auth/AuthDisable`: AuthDisable disables authentication.
     *
     * @since 1.0.0
     */
    public val AUTH_DISABLE: Rpc = Rpc(
        service = SERVICE,
        method = "AuthDisable",
        kind = RpcKind.UNARY,
        request = AuthDisableRequestMessage,
        response = AuthDisableResponseMessage,
    )

    /**
     * The method `etcdserverpb.Auth/AuthStatus`: AuthStatus displays authentication status.
     *
     * @since 1.0.0
     */
    public val AUTH_STATUS: Rpc = Rpc(
        service = SERVICE,
        method = "AuthStatus",
        kind = RpcKind.UNARY,
        request = AuthStatusRequestMessage,
        response = AuthStatusResponseMessage,
    )

    /**
     * The method `etcdserverpb.Auth/Authenticate`: Authenticate processes an authenticate request.
     *
     * @since 1.0.0
     */
    public val AUTHENTICATE: Rpc = Rpc(
        service = SERVICE,
        method = "Authenticate",
        kind = RpcKind.UNARY,
        request = AuthenticateRequestMessage,
        response = AuthenticateResponseMessage,
    )

    /**
     * The method `etcdserverpb.Auth/UserAdd`: UserAdd adds a new user. User name cannot be empty.
     *
     * @since 1.0.0
     */
    public val USER_ADD: Rpc = Rpc(
        service = SERVICE,
        method = "UserAdd",
        kind = RpcKind.UNARY,
        request = AuthUserAddRequestMessage,
        response = AuthUserAddResponseMessage,
    )

    /**
     * The method `etcdserverpb.Auth/UserGet`: UserGet gets detailed user information.
     *
     * @since 1.0.0
     */
    public val USER_GET: Rpc = Rpc(
        service = SERVICE,
        method = "UserGet",
        kind = RpcKind.UNARY,
        request = AuthUserGetRequestMessage,
        response = AuthUserGetResponseMessage,
    )

    /**
     * The method `etcdserverpb.Auth/UserList`: UserList gets a list of all users.
     *
     * @since 1.0.0
     */
    public val USER_LIST: Rpc = Rpc(
        service = SERVICE,
        method = "UserList",
        kind = RpcKind.UNARY,
        request = AuthUserListRequestMessage,
        response = AuthUserListResponseMessage,
    )

    /**
     * The method `etcdserverpb.Auth/UserDelete`: UserDelete deletes a specified user.
     *
     * @since 1.0.0
     */
    public val USER_DELETE: Rpc = Rpc(
        service = SERVICE,
        method = "UserDelete",
        kind = RpcKind.UNARY,
        request = AuthUserDeleteRequestMessage,
        response = AuthUserDeleteResponseMessage,
    )

    /**
     * The method `etcdserverpb.Auth/UserChangePassword`: UserChangePassword changes the password of a specified
     * user.
     *
     * @since 1.0.0
     */
    public val USER_CHANGE_PASSWORD: Rpc = Rpc(
        service = SERVICE,
        method = "UserChangePassword",
        kind = RpcKind.UNARY,
        request = AuthUserChangePasswordRequestMessage,
        response = AuthUserChangePasswordResponseMessage,
    )

    /**
     * The method `etcdserverpb.Auth/UserGrantRole`: UserGrantRole grants a role to a specified user.
     *
     * @since 1.0.0
     */
    public val USER_GRANT_ROLE: Rpc = Rpc(
        service = SERVICE,
        method = "UserGrantRole",
        kind = RpcKind.UNARY,
        request = AuthUserGrantRoleRequestMessage,
        response = AuthUserGrantRoleResponseMessage,
    )

    /**
     * The method `etcdserverpb.Auth/UserRevokeRole`: UserRevokeRole revokes a role of specified user.
     *
     * @since 1.0.0
     */
    public val USER_REVOKE_ROLE: Rpc = Rpc(
        service = SERVICE,
        method = "UserRevokeRole",
        kind = RpcKind.UNARY,
        request = AuthUserRevokeRoleRequestMessage,
        response = AuthUserRevokeRoleResponseMessage,
    )

    /**
     * The method `etcdserverpb.Auth/RoleAdd`: RoleAdd adds a new role. Role name cannot be empty.
     *
     * @since 1.0.0
     */
    public val ROLE_ADD: Rpc = Rpc(
        service = SERVICE,
        method = "RoleAdd",
        kind = RpcKind.UNARY,
        request = AuthRoleAddRequestMessage,
        response = AuthRoleAddResponseMessage,
    )

    /**
     * The method `etcdserverpb.Auth/RoleGet`: RoleGet gets detailed role information.
     *
     * @since 1.0.0
     */
    public val ROLE_GET: Rpc = Rpc(
        service = SERVICE,
        method = "RoleGet",
        kind = RpcKind.UNARY,
        request = AuthRoleGetRequestMessage,
        response = AuthRoleGetResponseMessage,
    )

    /**
     * The method `etcdserverpb.Auth/RoleList`: RoleList gets lists of all roles.
     *
     * @since 1.0.0
     */
    public val ROLE_LIST: Rpc = Rpc(
        service = SERVICE,
        method = "RoleList",
        kind = RpcKind.UNARY,
        request = AuthRoleListRequestMessage,
        response = AuthRoleListResponseMessage,
    )

    /**
     * The method `etcdserverpb.Auth/RoleDelete`: RoleDelete deletes a specified role.
     *
     * @since 1.0.0
     */
    public val ROLE_DELETE: Rpc = Rpc(
        service = SERVICE,
        method = "RoleDelete",
        kind = RpcKind.UNARY,
        request = AuthRoleDeleteRequestMessage,
        response = AuthRoleDeleteResponseMessage,
    )

    /**
     * The method `etcdserverpb.Auth/RoleGrantPermission`: RoleGrantPermission grants a permission of a specified
     * key or range to a specified role.
     *
     * @since 1.0.0
     */
    public val ROLE_GRANT_PERMISSION: Rpc = Rpc(
        service = SERVICE,
        method = "RoleGrantPermission",
        kind = RpcKind.UNARY,
        request = AuthRoleGrantPermissionRequestMessage,
        response = AuthRoleGrantPermissionResponseMessage,
    )

    /**
     * The method `etcdserverpb.Auth/RoleRevokePermission`: RoleRevokePermission revokes a key or range permission
     * of a specified role.
     *
     * @since 1.0.0
     */
    public val ROLE_REVOKE_PERMISSION: Rpc = Rpc(
        service = SERVICE,
        method = "RoleRevokePermission",
        kind = RpcKind.UNARY,
        request = AuthRoleRevokePermissionRequestMessage,
        response = AuthRoleRevokePermissionResponseMessage,
    )
}
