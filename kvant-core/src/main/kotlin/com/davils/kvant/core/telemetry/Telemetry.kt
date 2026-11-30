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

import com.davils.kollect.core.MeterRegistry
import com.davils.kollect.core.trace.Tracer
import com.davils.konfetti.core.EventBus

/**
 * Where a client reports what it does: meters to a registry of Kollect, events to a bus of Konfetti and spans to a
 * tracer. kvant never logs.
 *
 * The names of the meters, spans and topics never change once released; a meter of a call carries the service, the
 * method and the outcome as labels, never a key, a value or a user.
 *
 * @property meters the registry of the meters, or `null` for none.
 * @property events the bus of the events on the topic [ClientEvent.TOPIC], or `null` for none.
 * @property tracer the tracer of the spans of the calls.
 * @since 1.0.0
 */
public class Telemetry internal constructor(
    public val meters: MeterRegistry?,
    public val events: EventBus?,
    public val tracer: Tracer,
) {
    /**
     * Shows which sinks are set.
     *
     * @return the telemetry as text.
     * @since 1.0.0
     */
    override fun toString(): String =
        "Telemetry(meters=${meters != null}, events=${events != null}, tracer=${tracer != Tracer.None})"

    /**
     * The telemetry that reports nothing.
     *
     * @since 1.0.0
     */
    public companion object {
        /**
         * Reports nothing: no meters, no events and no spans.
         *
         * @since 1.0.0
         */
        public val None: Telemetry = Telemetry(meters = null, events = null, tracer = Tracer.None)
    }
}
