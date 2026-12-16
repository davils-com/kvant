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

package com.davils.kvant.concurrency

import com.davils.kore.core.failure.attempted
import com.davils.kvant.concurrency.internal.CoordinationLog
import com.davils.kvant.core.namespace.Namespace
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val SESSION: String = "session"

/**
 * Opens a session on this namespace: grants a lease, or takes over the one it is given, and keeps it alive in
 * [scope] until the session is closed or the lease is lost.
 *
 * @receiver the client or namespace the session belongs to.
 * @param scope the scope that keeps the lease alive; cancelling it ends the session without revoking the lease.
 * @param configure configures the session.
 * @return the open session, which the caller closes.
 * @throws com.davils.kore.core.validation.report.ValidationException if the configuration is invalid.
 * @throws com.davils.kvant.core.failure.EtcdException if etcd refuses the lease.
 * @since 1.0.0
 */
public suspend fun Namespace.session(scope: CoroutineScope, configure: SessionBuilder.() -> Unit = {}): Session {
    val builder = SessionBuilder()
    builder.configure()
    val settings = builder.build()
    val lease = settings.lease.takeIf { it != 0L } ?: leases.grant(settings.ttl).id
    val log = CoordinationLog(this, SESSION)
    log.sessionOpened(lease, settings.ttl)
    val keeper = scope.launch { keptAlive(lease, log) }
    return Session(
        namespace = this,
        lease = lease,
        ttl = settings.ttl,
        keeper = keeper,
        closeTimeout = settings.closeTimeout,
        log = log,
    )
}

private suspend fun Namespace.keptAlive(lease: Long, log: CoordinationLog) {
    attempted { leases.keepAlive(lease).collect { } }.onFailure { lost -> log.sessionEnded(lease, lost) }
}
