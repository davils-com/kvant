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

/**
 * The values of the enum `etcdserverpb.AlarmType` of the etcd API.
 *
 * @since 1.0.0
 */
@DavilsInternal
@DavilsGenerated(
    by = "kvant schema generator",
    from = "etcd v3.7.4 api/etcdserverpb/rpc.proto",
)
public object AlarmType {
    /**
     * The value `NONE` (0).
     *
     * @since 1.0.0
     */
    public const val NONE: Long = 0L

    /**
     * The value `NOSPACE` (1).
     *
     * @since 1.0.0
     */
    public const val NOSPACE: Long = 1L

    /**
     * The value `CORRUPT` (2).
     *
     * @since 1.0.0
     */
    public const val CORRUPT: Long = 2L
}
