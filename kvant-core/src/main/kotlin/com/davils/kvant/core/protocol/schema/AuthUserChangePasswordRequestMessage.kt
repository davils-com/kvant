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
import com.davils.kvant.core.protocol.Field
import com.davils.kvant.core.protocol.FieldKind
import com.davils.kvant.core.protocol.Schema

/**
 * The message `etcdserverpb.AuthUserChangePasswordRequest` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object AuthUserChangePasswordRequestMessage : Schema("etcdserverpb.AuthUserChangePasswordRequest") {
    /**
     * The field `name` (1) of `etcdserverpb.AuthUserChangePasswordRequest`: name is the name of the user whose
     * password is being changed.
     *
     * @since 1.0.0
     */
    public val NAME: Field = field(number = 1, name = "name", kind = FieldKind.STRING)

    /**
     * The field `password` (2) of `etcdserverpb.AuthUserChangePasswordRequest`: password is the new password for
     * the user. Note that this field will be removed in the API layer.
     *
     * @since 1.0.0
     */
    public val PASSWORD: Field = field(number = 2, name = "password", kind = FieldKind.STRING)

    /**
     * The field `hashedPassword` (3) of `etcdserverpb.AuthUserChangePasswordRequest`: hashedPassword is the new
     * password for the user. Note that this field will be initialized in the API layer.
     *
     * @since 1.0.0
     */
    public val HASHED_PASSWORD: Field = field(number = 3, name = "hashedPassword", kind = FieldKind.STRING)
}
