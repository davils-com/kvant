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

package com.davils.kvant.core.protocol

import com.davils.kore.core.annotation.DavilsInternal

/**
 * One method of a gRPC service of etcd: where it is called and which messages it exchanges.
 *
 * @property service the full name of the service, such as `etcdserverpb.KV`.
 * @property method the name of the method, such as `Range`.
 * @property kind how many messages the method sends and receives.
 * @property request the schema of the requests.
 * @property response the schema of the responses.
 * @since 1.0.0
 */
@DavilsInternal
public class Rpc internal constructor(
    public val service: String,
    public val method: String,
    public val kind: RpcKind,
    public val request: Schema,
    public val response: Schema,
) {
    /**
     * The full name of the method, such as `etcdserverpb.KV/Range`.
     *
     * @since 1.0.0
     */
    public val fullName: String = "$service/$method"

    /**
     * Shows the full name of the method.
     *
     * @return the name.
     * @since 1.0.0
     */
    override fun toString(): String = fullName
}
