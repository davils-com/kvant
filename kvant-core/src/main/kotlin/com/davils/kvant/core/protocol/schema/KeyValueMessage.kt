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
 * The message `mvccpb.KeyValue` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/mvccpb/kv.proto",
)
public object KeyValueMessage : Schema("mvccpb.KeyValue") {
    /**
     * The field `key` (1) of `mvccpb.KeyValue`: key is the key in bytes. An empty key is not allowed.
     *
     * @since 1.0.0
     */
    public val KEY: Field = field(number = 1, name = "key", kind = FieldKind.BYTES)

    /**
     * The field `create_revision` (2) of `mvccpb.KeyValue`: create_revision is the revision of last creation on
     * this key.
     *
     * @since 1.0.0
     */
    public val CREATE_REVISION: Field = field(number = 2, name = "create_revision", kind = FieldKind.INT64)

    /**
     * The field `mod_revision` (3) of `mvccpb.KeyValue`: mod_revision is the revision of last modification on this
     * key.
     *
     * @since 1.0.0
     */
    public val MOD_REVISION: Field = field(number = 3, name = "mod_revision", kind = FieldKind.INT64)

    /**
     * The field `version` (4) of `mvccpb.KeyValue`: version is the version of the key. A deletion resets the
     * version to zero and any modification of the key increases its version.
     *
     * @since 1.0.0
     */
    public val VERSION: Field = field(number = 4, name = "version", kind = FieldKind.INT64)

    /**
     * The field `value` (5) of `mvccpb.KeyValue`: value is the value held by the key, in bytes.
     *
     * @since 1.0.0
     */
    public val VALUE: Field = field(number = 5, name = "value", kind = FieldKind.BYTES)

    /**
     * The field `lease` (6) of `mvccpb.KeyValue`: lease is the ID of the lease that attached to key. When the
     * attached lease expires, the key will be deleted. If lease is 0, then no lease is attached to the key.
     *
     * @since 1.0.0
     */
    public val LEASE: Field = field(number = 6, name = "lease", kind = FieldKind.INT64)
}
