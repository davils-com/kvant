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

package com.davils.kvant.core.internal.client

import com.davils.kvant.core.failure.EtcdFailure

internal const val OUTCOME_OK: String = "ok"

internal fun outcomeOf(failure: EtcdFailure): String = when (failure) {
    is EtcdFailure.Server -> "server"
    is EtcdFailure.Compacted -> "compacted"
    is EtcdFailure.OutcomeUnknown -> "outcome-unknown"
    is EtcdFailure.Transport -> "transport"
    is EtcdFailure.Refused -> "refused"
    EtcdFailure.Unreachable -> "unreachable"
    EtcdFailure.DeadlineExceeded -> "deadline-exceeded"
    EtcdFailure.Malformed -> "malformed"
    EtcdFailure.Closed -> "closed"
}
