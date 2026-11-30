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
import com.davils.kore.core.annotation.DavilsDsl

/**
 * The builder of a [Telemetry], used by `telemetry { }` of a client.
 *
 * A builder is not thread-safe and is used only inside its block.
 *
 * @since 1.0.0
 */
@DavilsDsl
public class TelemetryBuilder internal constructor() {
    private var registry: MeterRegistry? = null
    private var bus: EventBus? = null

    /**
     * The tracer of the spans of the calls; [Tracer.None] unless it is set.
     *
     * @since 1.0.0
     */
    public var tracer: Tracer = Tracer.None

    /**
     * Reports the meters of the client to a registry.
     *
     * @param registry the registry.
     * @since 1.0.0
     */
    public fun meters(registry: MeterRegistry) {
        this.registry = registry
    }

    /**
     * Publishes the events of the client to a bus, on the topic [ClientEvent.TOPIC].
     *
     * @param bus the bus.
     * @since 1.0.0
     */
    public fun events(bus: EventBus) {
        this.bus = bus
    }

    internal fun build(): Telemetry = Telemetry(meters = registry, events = bus, tracer = tracer)
}
