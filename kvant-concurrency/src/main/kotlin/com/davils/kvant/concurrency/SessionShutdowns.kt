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

import com.davils.knot.shutdown.ShutdownPlanBuilder

private const val DEFAULT_SESSION_NAME: String = "etcd-session"

/**
 * Closes a session in the stop phase: revokes its lease, which frees every lock, candidacy and barrier place it
 * held at once instead of after its time to live, while the client is still open.
 *
 * Moved from `com.davils.kvant.shutdown` of the former module kvant-shutdown.
 *
 * @receiver the shutdown plan.
 * @param session the session.
 * @param name the name of the task in the report.
 * @since 2.0.0
 */
public fun ShutdownPlanBuilder<*>.session(session: Session, name: String = DEFAULT_SESSION_NAME) {
    stop {
        task(name) {
            action { session.close() }
        }
    }
}
