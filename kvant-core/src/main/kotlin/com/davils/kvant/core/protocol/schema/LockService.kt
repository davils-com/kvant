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
 * The methods of the gRPC service `v3lockpb.Lock` of etcd.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 server/etcdserver/api/v3lock/v3lockpb/v3lock.proto",
)
public object LockService {
    private const val SERVICE: String = "v3lockpb.Lock"

    /**
     * The method `v3lockpb.Lock/Lock`: Lock acquires a distributed shared lock on a given named lock. On success,
     * it will return a unique key that exists so long as the lock is held by the caller. This key can be used in
     * conjunction with transactions to safely ensure updates to etcd only occur while holding lock ownership. The
     * lock is held until Unlock is called on the key or the lease associate with the owner expires.
     *
     * @since 1.0.0
     */
    public val LOCK: Rpc = Rpc(
        service = SERVICE,
        method = "Lock",
        kind = RpcKind.UNARY,
        request = LockRequestMessage,
        response = LockResponseMessage,
    )

    /**
     * The method `v3lockpb.Lock/Unlock`: Unlock takes a key returned by Lock and releases the hold on lock. The
     * next Lock caller waiting for the lock will then be woken up and given ownership of the lock.
     *
     * @since 1.0.0
     */
    public val UNLOCK: Rpc = Rpc(
        service = SERVICE,
        method = "Unlock",
        kind = RpcKind.UNARY,
        request = UnlockRequestMessage,
        response = UnlockResponseMessage,
    )
}
