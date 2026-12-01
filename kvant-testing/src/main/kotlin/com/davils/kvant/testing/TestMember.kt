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

package com.davils.kvant.testing

import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.testing.internal.FakeMember

/**
 * One member of a [TestEtcd], which a test can take down and bring back.
 *
 * @property endpoint the endpoint a client reaches the member at.
 * @since 1.0.0
 */
public class TestMember internal constructor(private val member: FakeMember, public val endpoint: Endpoint) {
    /**
     * The ID of the member.
     *
     * @since 1.0.0
     */
    public val id: Long get() = member.id

    /**
     * Whether the member is down and refuses every call with `UNAVAILABLE`.
     *
     * @since 1.0.0
     */
    public val isDown: Boolean get() = member.isDown

    /**
     * Takes the member down: it refuses every call and breaks its streams.
     *
     * @since 1.0.0
     */
    public fun down() {
        member.isDown = true
    }

    /**
     * Brings the member back.
     *
     * @since 1.0.0
     */
    public fun up() {
        member.isDown = false
    }

    /**
     * Freezes the member like a paused process: it keeps its connections open, but answers no call, sends nothing on
     * its streams and drops what it would have sent, until it is thawed. A client notices it only through its
     * deadlines and its checks of the streams.
     *
     * @since 1.1.0
     */
    public fun freeze() {
        member.isFrozen = true
    }

    /**
     * Thaws a frozen member; it answers again from the next call or message on.
     *
     * @since 1.1.0
     */
    public fun thaw() {
        member.isFrozen = false
    }

    internal fun publish() {
        member.clientUrls = listOf(endpoint.toString())
    }

    /**
     * Shows the endpoint and whether the member is down.
     *
     * @return the member as text.
     * @since 1.0.0
     */
    override fun toString(): String = "TestMember(endpoint=$endpoint, isDown=$isDown)"
}
