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
 * The message `etcdserverpb.TxnResponse` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object TxnResponseMessage : Schema("etcdserverpb.TxnResponse") {
    /**
     * The field `header` (1) of `etcdserverpb.TxnResponse`.
     *
     * @since 1.0.0
     */
    public val HEADER: Field = field(
        number = 1,
        name = "header",
        kind = FieldKind.MESSAGE,
        target = { ResponseHeaderMessage },
    )

    /**
     * The field `succeeded` (2) of `etcdserverpb.TxnResponse`: succeeded is set to true if the compare evaluated to
     * true or false otherwise.
     *
     * @since 1.0.0
     */
    public val SUCCEEDED: Field = field(number = 2, name = "succeeded", kind = FieldKind.BOOL)

    /**
     * The field `responses` (3) of `etcdserverpb.TxnResponse`: responses is a list of responses corresponding to
     * the results from applying success if succeeded is true or failure if succeeded is false.
     *
     * @since 1.0.0
     */
    public val RESPONSES: Field = field(
        number = 3,
        name = "responses",
        kind = FieldKind.MESSAGE,
        isRepeated = true,
        target = { ResponseOpMessage },
    )
}
