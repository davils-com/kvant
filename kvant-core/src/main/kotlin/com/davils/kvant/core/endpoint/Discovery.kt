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

@file:OptIn(DavilsInternal::class)

package com.davils.kvant.core.endpoint

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kore.core.validation.violation.ViolationCode
import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.Limits

private const val NONE: String = "none"

/**
 * Where a client finds the members of etcd: a fixed list of [endpoints], a [dnsSrv] lookup or both, optionally kept
 * in step with the cluster by [memberSync].
 *
 * A discovery is immutable and safe to share between threads.
 *
 * @since 1.0.0
 */
public class Discovery internal constructor(builder: DiscoveryBuilder) : Validatable {
    private val written: List<String?> = builder.written.toList()

    /**
     * The endpoints given by URL or by value, in their order, without duplicates and without the URLs that are not
     * valid.
     *
     * @since 1.0.0
     */
    public val endpoints: List<Endpoint> = builder.endpoints.distinct().immutableList()

    /**
     * The DNS SRV lookup, or `null` for none.
     *
     * @since 1.0.0
     */
    public val dnsSrv: DnsSrv? = builder.dnsSrv

    /**
     * The synchronisation with the membership of the cluster, or `null` for none.
     *
     * @since 1.0.0
     */
    public val memberSync: MemberSync? = builder.memberSync

    internal val isSecure: Boolean
        get() = endpoints.all(Endpoint::isSecure) && dnsSrv?.isSecure != false

    /**
     * Reports a URL that is not a valid endpoint with the code [ClientViolationCodes.INVALID_ENDPOINT], without
     * quoting it; a discovery without any source with the code [ViolationCode.REQUIRED]; more than
     * [Limits.MAX_ENDPOINTS] endpoints with the code [ViolationCode.TOO_MANY]; and endpoints that mix TLS and
     * plaintext with the code [ClientViolationCodes.INSECURE_TRANSPORT].
     *
     * @receiver the validation that collects the violations.
     * @since 1.0.0
     */
    override fun ValidationScope.validate() {
        each(::endpoints, written) { url ->
            if (url == null) fail("is not a valid endpoint of etcd", ClientViolationCodes.INVALID_ENDPOINT)
        }
        if (endpoints.isEmpty() && dnsSrv == null) {
            fail(
                ::endpoints,
                "needs an endpoint or a lookup",
                ViolationCode.REQUIRED,
            )
        }
        if (endpoints.size > Limits.MAX_ENDPOINTS) fail(::endpoints, "holds too many endpoints", ViolationCode.TOO_MANY)
        val looked = dnsSrv?.run { EndpointScheme.HTTPS.takeIf { isSecure } ?: EndpointScheme.HTTP }
        val schemes = endpoints.map(Endpoint::scheme).toSet() + listOfNotNull(looked)
        if (schemes.size > 1) fail(::endpoints, "mixes TLS and plaintext", ClientViolationCodes.INSECURE_TRANSPORT)
    }

    /**
     * Shows the endpoints, the lookup and the synchronisation.
     *
     * @return the discovery as text.
     * @since 1.0.0
     */
    override fun toString(): String =
        "Discovery(endpoints=$endpoints, dnsSrv=${dnsSrv ?: NONE}, memberSync=${memberSync ?: NONE})"
}
