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
 * The message `v3lockpb.LockRequest` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 server/etcdserver/api/v3lock/v3lockpb/v3lock.proto",
)
public object LockRequestMessage : Schema("v3lockpb.LockRequest") {
    /**
     * The field `name` (1) of `v3lockpb.LockRequest`: name is the identifier for the distributed shared lock to be
     * acquired.
     *
     * @since 1.0.0
     */
    public val NAME: Field = field(number = 1, name = "name", kind = FieldKind.BYTES)

    /**
     * The field `lease` (2) of `v3lockpb.LockRequest`: lease is the ID of the lease that will be attached to
     * ownership of the lock. If the lease expires or is revoked and currently holds the lock, the lock is
     * automatically released. Calls to Lock with the same lease will be treated as a single acquisition; locking
     * twice with the same lease is a no-op.
     *
     * @since 1.0.0
     */
    public val LEASE: Field = field(number = 2, name = "lease", kind = FieldKind.INT64)
}
