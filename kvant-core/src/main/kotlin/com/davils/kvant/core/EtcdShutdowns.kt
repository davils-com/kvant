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

package com.davils.kvant.core

import com.davils.knot.shutdown.ShutdownPlanBuilder

private const val DEFAULT_CLIENT_NAME: String = "etcd-client"

/**
 * Shuts the etcd client down in the release phase, after the work of the stop phase, which may still need etcd,
 * ended: its watches and keepalives end and its channels close, as [EtcdClient.shutdown] describes.
 *
 * Moved from `com.davils.kvant.shutdown` of the former module kvant-shutdown.
 *
 * @receiver the shutdown plan.
 * @param client the client.
 * @param name the name of the task in the report.
 * @since 2.0.0
 */
public fun ShutdownPlanBuilder<*>.etcdClient(client: EtcdClient, name: String = DEFAULT_CLIENT_NAME) {
    release {
        task(name) {
            action { client.shutdown() }
        }
    }
}
