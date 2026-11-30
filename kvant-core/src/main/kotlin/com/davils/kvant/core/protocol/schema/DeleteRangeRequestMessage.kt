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
 * The message `etcdserverpb.DeleteRangeRequest` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object DeleteRangeRequestMessage : Schema("etcdserverpb.DeleteRangeRequest") {
    /**
     * The field `key` (1) of `etcdserverpb.DeleteRangeRequest`: key is the first key to delete in the range.
     *
     * @since 1.0.0
     */
    public val KEY: Field = field(number = 1, name = "key", kind = FieldKind.BYTES)

    /**
     * The field `range_end` (2) of `etcdserverpb.DeleteRangeRequest`: range_end is the key following the last key
     * to delete for the range (key, range_end). If range_end is not given, the range is defined to contain only the
     * key argument. If range_end is one bit larger than the given key, then the range is all the keys with the
     * prefix (the given key). If range_end is '\0', the range is all keys greater than or equal to the key
     * argument.
     *
     * @since 1.0.0
     */
    public val RANGE_END: Field = field(number = 2, name = "range_end", kind = FieldKind.BYTES)

    /**
     * The field `prev_kv` (3) of `etcdserverpb.DeleteRangeRequest`: If prev_kv is set, etcd gets the previous
     * key-value pairs before deleting it. The previous key-value pairs will be returned in the delete response.
     *
     * @since 1.0.0
     */
    public val PREV_KV: Field = field(number = 3, name = "prev_kv", kind = FieldKind.BOOL)
}
