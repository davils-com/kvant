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
 * The message `etcdserverpb.TxnRequest` of the etcd API.
 *
 * From google paxosdb paper: Our implementation hinges around a powerful primitive which we call MultiOp. All other
 * database operations except for iteration are implemented as a single call to MultiOp. A MultiOp is applied
 * atomically and consists of three components: 1. A list of tests called guard. Each test in guard checks a single
 * entry in the database. It may check for the absence or presence of a value, or compare with a given value. Two
 * different tests in the guard may apply to the same or different entries in the database. All tests in the guard
 * are applied and MultiOp returns the results. If all tests are true, MultiOp executes t op (see item 2 below),
 * otherwise it executes f op (see item 3 below). 2. A list of database operations called t op. Each operation in
 * the list is either an insert, delete, or lookup operation, and applies to a single database entry. Two different
 * operations in the list may apply to the same or different entries in the database. These operations are executed
 * if guard evaluates to true. 3. A list of database operations called f op. Like t op, but executed if guard
 * evaluates to false.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object TxnRequestMessage : Schema("etcdserverpb.TxnRequest") {
    /**
     * The field `compare` (1) of `etcdserverpb.TxnRequest`: compare is a list of predicates representing a
     * conjunction of terms. If the comparisons succeed, then the success requests will be processed in order, and
     * the response will contain their respective responses in order. If the comparisons fail, then the failure
     * requests will be processed in order, and the response will contain their respective responses in order.
     *
     * @since 1.0.0
     */
    public val COMPARE: Field = field(
        number = 1,
        name = "compare",
        kind = FieldKind.MESSAGE,
        isRepeated = true,
        target = { CompareMessage },
    )

    /**
     * The field `success` (2) of `etcdserverpb.TxnRequest`: success is a list of requests which will be applied
     * when compare evaluates to true.
     *
     * @since 1.0.0
     */
    public val SUCCESS: Field = field(
        number = 2,
        name = "success",
        kind = FieldKind.MESSAGE,
        isRepeated = true,
        target = { RequestOpMessage },
    )

    /**
     * The field `failure` (3) of `etcdserverpb.TxnRequest`: failure is a list of requests which will be applied
     * when compare evaluates to false.
     *
     * @since 1.0.0
     */
    public val FAILURE: Field = field(
        number = 3,
        name = "failure",
        kind = FieldKind.MESSAGE,
        isRepeated = true,
        target = { RequestOpMessage },
    )
}
