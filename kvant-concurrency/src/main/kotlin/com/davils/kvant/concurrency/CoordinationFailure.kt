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

/**
 * Why a lock, an election or a transaction of software transactional memory failed beyond what etcd reported.
 *
 * @since 1.0.0
 */
public sealed interface CoordinationFailure {
    /**
     * The lease of the session was lost, so etcd deleted the keys the session held.
     *
     * @since 1.0.0
     */
    public data object SessionExpired : CoordinationFailure {
        override fun toString(): String = "the lease of the session was lost"
    }

    /**
     * The mutex is not held by this contender, so nothing can be fenced by it.
     *
     * @since 1.0.0
     */
    public data object NotHeld : CoordinationFailure {
        override fun toString(): String = "the mutex is not held"
    }

    /**
     * The campaign is not the leader, or no longer, so it cannot proclaim.
     *
     * @since 1.0.0
     */
    public data object NotLeader : CoordinationFailure {
        override fun toString(): String = "the campaign is not the leader"
    }

    /**
     * A transaction of software transactional memory met a conflict on every attempt it was allowed.
     *
     * @since 1.0.0
     */
    public data object AttemptsExhausted : CoordinationFailure {
        override fun toString(): String = "every attempt of the transaction met a conflict"
    }
}
