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

package com.davils.kvant.sync

import com.davils.kore.kheck.Logger
import com.davils.kore.kheck.warn
import com.davils.kvant.core.namespace.Namespace

private const val KVANT: String = "kvant"
private const val SYNC: String = "sync"
private const val MIRROR: String = "mirror"

internal class MirrorLog(namespace: Namespace) {
    private val client: String = namespace.configuration.name
    private val logger: Logger = mirrorLoggerOf(namespace.configuration.logger)

    fun historySkipped(from: Long, revision: Long) {
        logger.warn {
            field(name = "client", value = client)
            field(name = "historyFrom", value = from)
            field(name = "revision", value = revision)
            "A mirror skipped the history that etcd compacted and follows from its snapshot"
        }
    }

    private companion object {
        fun mirrorLoggerOf(root: Logger): Logger {
            val kvant = root.child(KVANT)
            return kvant.child(SYNC).child(MIRROR)
        }
    }
}
