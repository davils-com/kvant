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
 * The message `etcdserverpb.PutRequest` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object PutRequestMessage : Schema("etcdserverpb.PutRequest") {
    /**
     * The field `key` (1) of `etcdserverpb.PutRequest`: key is the key, in bytes, to put into the key-value store.
     *
     * @since 1.0.0
     */
    public val KEY: Field = field(number = 1, name = "key", kind = FieldKind.BYTES)

    /**
     * The field `value` (2) of `etcdserverpb.PutRequest`: value is the value, in bytes, to associate with the key
     * in the key-value store.
     *
     * @since 1.0.0
     */
    public val VALUE: Field = field(number = 2, name = "value", kind = FieldKind.BYTES)

    /**
     * The field `lease` (3) of `etcdserverpb.PutRequest`: lease is the lease ID to associate with the key in the
     * key-value store. A lease value of 0 indicates no lease.
     *
     * @since 1.0.0
     */
    public val LEASE: Field = field(number = 3, name = "lease", kind = FieldKind.INT64)

    /**
     * The field `prev_kv` (4) of `etcdserverpb.PutRequest`: If prev_kv is set, etcd gets the previous key-value
     * pair before changing it. The previous key-value pair will be returned in the put response.
     *
     * @since 1.0.0
     */
    public val PREV_KV: Field = field(number = 4, name = "prev_kv", kind = FieldKind.BOOL)

    /**
     * The field `ignore_value` (5) of `etcdserverpb.PutRequest`: If ignore_value is set, etcd updates the key using
     * its current value. Returns an error if the key does not exist.
     *
     * @since 1.0.0
     */
    public val IGNORE_VALUE: Field = field(number = 5, name = "ignore_value", kind = FieldKind.BOOL)

    /**
     * The field `ignore_lease` (6) of `etcdserverpb.PutRequest`: If ignore_lease is set, etcd updates the key using
     * its current lease. Returns an error if the key does not exist.
     *
     * @since 1.0.0
     */
    public val IGNORE_LEASE: Field = field(number = 6, name = "ignore_lease", kind = FieldKind.BOOL)
}
