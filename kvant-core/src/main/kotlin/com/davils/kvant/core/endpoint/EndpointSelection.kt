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

package com.davils.kvant.core.endpoint

/**
 * How a client picks the member for the next call among the members it can reach.
 *
 * Whatever the strategy, a member that failed recently is skipped while its circuit is open, and a member that is
 * not ready is never picked for a write, so a write is only sent where it can be sent.
 *
 * @since 1.0.0
 */
public enum class EndpointSelection {
    /**
     * Takes the members in turn, which spreads the load evenly.
     *
     * @since 1.0.0
     */
    ROUND_ROBIN,

    /**
     * Takes the leader of the cluster while it is known and reachable, and the others in turn otherwise; a write then
     * skips the hop from a follower to the leader.
     *
     * @since 1.0.0
     */
    LEADER_PREFERRED,

    /**
     * Takes a member at random, with the secure randomness of Kore.
     *
     * @since 1.0.0
     */
    RANDOM,
}
