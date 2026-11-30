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

import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder

/**
 * The builder of a [Discovery], used by `discovery { }` of a client.
 *
 * A builder is not thread-safe. Once it was evaluated, every change throws an [IllegalStateException].
 *
 * @since 1.0.0
 */
@DavilsDsl
public class DiscoveryBuilder internal constructor() : ValidatingBuilder<Discovery>() {
    internal val written: MutableList<String?> = mutableListOf()
    internal val endpoints: MutableList<Endpoint> = mutableListOf()
    internal var dnsSrv: DnsSrv? = null
    internal var memberSync: MemberSync? = null

    override val subject: String get() = "discovery"

    /**
     * Adds endpoints by their URLs, such as `static("https://etcd-0:2379", "https://etcd-1:2379")`.
     *
     * A URL that is not a valid endpoint is reported by the validation without being quoted.
     *
     * @param urls the URLs of the members.
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public fun static(vararg urls: String) {
        checkOpen()
        urls.forEach { url ->
            val endpoint = Endpoint.parseOrNull(url)
            written += endpoint?.let { url }
            endpoint?.let(endpoints::add)
        }
    }

    /**
     * Adds endpoints that were parsed already.
     *
     * @param endpoints the endpoints of the members.
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public fun static(endpoints: Iterable<Endpoint>) {
        checkOpen()
        endpoints.forEach { endpoint ->
            written += endpoint.toString()
            this.endpoints += endpoint
        }
    }

    /**
     * Looks the members up through the DNS SRV records of a domain, such as `dnsSrv("example.com")`.
     *
     * @param domain the domain whose records are looked up.
     * @param block configures the lookup.
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public fun dnsSrv(domain: String, block: DnsSrvBuilder.() -> Unit = {}) {
        dnsSrv = nested(DnsSrvBuilder(domain), ::dnsSrv, block) ?: return
    }

    /**
     * Keeps the endpoints in step with the membership of the cluster, such as `memberSync { interval = 1.minutes }`.
     *
     * @param block configures the synchronisation.
     * @throws IllegalStateException if this builder was evaluated already.
     * @since 1.0.0
     */
    public fun memberSync(block: MemberSyncBuilder.() -> Unit = {}) {
        memberSync = nested(MemberSyncBuilder(), ::memberSync, block) ?: return
    }

    override fun assemble(): Discovery = Discovery(this)
}
