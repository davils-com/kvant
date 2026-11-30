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

package com.davils.kvant.core.telemetry

import com.davils.konfetti.core.Event
import com.davils.konfetti.core.TopicKey
import com.davils.kore.core.validation.violation.ViolationCode
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.failure.StatusCode

/**
 * What a client publishes on the topic [TOPIC] of the bus of its [Telemetry].
 *
 * An event carries endpoints, codes, numbers and the names of methods, never a key, a value, a user or a token.
 * Publishing never blocks a call: an event is only built while the topic has consumers and is dropped when the bus
 * refuses it.
 *
 * @since 1.0.0
 */
public sealed interface ClientEvent : Event {
    /**
     * The name of the client that published the event.
     *
     * @since 1.0.0
     */
    public val client: String

    /**
     * The endpoints of the client changed, through DNS SRV or the membership of the cluster.
     *
     * @param client the name of the client that published the event.
     * @property endpoints the endpoints the client uses from now on.
     * @since 1.0.0
     */
    public class EndpointsChanged(override val client: String, public val endpoints: List<Endpoint>) : ClientEvent {
        /**
         * Shows the client and the endpoints.
         *
         * @return the event as text.
         * @since 1.0.0
         */
        override fun toString(): String = "EndpointsChanged(client=$client, endpoints=$endpoints)"
    }

    /**
     * The client refused to use an endpoint, such as a member older than the minimum version.
     *
     * @param client the name of the client that published the event.
     * @property endpoint the refused endpoint.
     * @property code why it was refused, such as [com.davils.kvant.core.ClientViolationCodes.VERSION_TOO_OLD].
     * @since 1.0.0
     */
    public class EndpointRefused(
        override val client: String,
        public val endpoint: Endpoint,
        public val code: ViolationCode,
    ) : ClientEvent {
        /**
         * Shows the client, the endpoint and the code.
         *
         * @return the event as text.
         * @since 1.0.0
         */
        override fun toString(): String = "EndpointRefused(client=$client, endpoint=$endpoint, code=${code.value})"
    }

    /**
     * A call failed in a way that allows another attempt, and the client tries again.
     *
     * @param client the name of the client that published the event.
     * @property method the full name of the method, such as `etcdserverpb.KV/Range`.
     * @property attempt the number of the attempt that failed, starting at 1.
     * @property code the gRPC code the attempt ended with.
     * @since 1.0.0
     */
    public class Retrying(
        override val client: String,
        public val method: String,
        public val attempt: Int,
        public val code: StatusCode,
    ) : ClientEvent {
        /**
         * Shows the client, the method, the attempt and the code.
         *
         * @return the event as text.
         * @since 1.0.0
         */
        override fun toString(): String = "Retrying(client=$client, method=$method, attempt=$attempt, code=$code)"
    }

    /**
     * A write was sent, but its outcome is unknown; the client did not send it again.
     *
     * @param client the name of the client that published the event.
     * @property method the full name of the method.
     * @property code the gRPC code the call ended with.
     * @since 1.0.0
     */
    public class OutcomeUnknown(
        override val client: String,
        public val method: String,
        public val code: StatusCode,
    ) : ClientEvent {
        /**
         * Shows the client, the method and the code.
         *
         * @return the event as text.
         * @since 1.0.0
         */
        override fun toString(): String = "OutcomeUnknown(client=$client, method=$method, code=$code)"
    }

    /**
     * The client traded its password for a new token.
     *
     * @param client the name of the client that published the event.
     * @since 1.0.0
     */
    public class TokenRefreshed(override val client: String) : ClientEvent {
        /**
         * Shows the client.
         *
         * @return the event as text.
         * @since 1.0.0
         */
        override fun toString(): String = "TokenRefreshed(client=$client)"
    }

    /**
     * A watch lost its stream and was created again, continuing after the last revision it delivered.
     *
     * @param client the name of the client that published the event.
     * @property revision the revision the watch continues from.
     * @since 1.0.0
     */
    public class WatchResumed(override val client: String, public val revision: Long) : ClientEvent {
        /**
         * Shows the client and the revision.
         *
         * @return the event as text.
         * @since 1.0.0
         */
        override fun toString(): String = "WatchResumed(client=$client, revision=$revision)"
    }

    /**
     * A lease the client kept alive expired or was revoked, so the keys attached to it are gone.
     *
     * @param client the name of the client that published the event.
     * @property lease the ID of the lease.
     * @since 1.0.0
     */
    public class LeaseLost(override val client: String, public val lease: Long) : ClientEvent {
        /**
         * Shows the client and the lease.
         *
         * @return the event as text.
         * @since 1.0.0
         */
        override fun toString(): String = "LeaseLost(client=$client, lease=$lease)"
    }

    /**
     * The topic of the events of every client.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * The topic `kvant.client`.
         *
         * @since 1.0.0
         */
        public val TOPIC: TopicKey<ClientEvent> = TopicKey("kvant.client")
    }
}
