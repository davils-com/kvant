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
import com.davils.kore.core.text.SafeText
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.endpoint.internal.isHostName
import com.davils.kvant.core.internal.checkDuration
import kotlin.time.Duration

private const val NONE: String = "none"

/**
 * Finds the members of etcd through the DNS SRV records of a domain, as etcd documents it: `_etcd-client-ssl._tcp`
 * for TLS and `_etcd-client._tcp` for plaintext, each with the suffix `-<serviceName>` when a service name is set.
 *
 * Every target must be a valid host name and at most [com.davils.kvant.core.Limits.MAX_ENDPOINTS] records are taken,
 * ordered by priority and weight; an answer that breaks one of these rules is refused as a whole.
 *
 * @since 1.0.0
 */
public class DnsSrv internal constructor(builder: DnsSrvBuilder) : Validatable {
    /**
     * The domain whose records are looked up, in lower case, such as `example.com`.
     *
     * @since 1.0.0
     */
    public val domain: String = builder.domain.lowercase()

    /**
     * The name of the service that is appended to the record name, or `null` for none.
     *
     * @since 1.0.0
     */
    public val serviceName: String? = builder.serviceName

    /**
     * Whether the records of TLS are looked up and the members are reached over TLS; `true` unless it is set.
     *
     * @since 1.0.0
     */
    public val isSecure: Boolean = builder.isSecure

    /**
     * How often the records are looked up again while the client runs, or `null` to look them up once.
     *
     * @since 1.0.0
     */
    public val refreshInterval: Duration? = builder.refreshInterval

    /**
     * The full name of the records, such as `_etcd-client-ssl._tcp.example.com`.
     *
     * @since 1.0.0
     */
    public val recordName: String
        get() {
            val service = serviceName?.let { name -> "-$name" }.orEmpty()
            val prefix = recordPrefix(isSecure)
            return "$prefix$service._tcp.$domain"
        }

    /**
     * Reports a domain or a service name that is not a valid host name with the code
     * [ClientViolationCodes.INVALID_ENDPOINT] and a refresh interval that is not positive and finite with the code
     * [ClientViolationCodes.INVALID_DURATION].
     *
     * @receiver the validation that collects the violations.
     * @since 1.0.0
     */
    override fun ValidationScope.validate() {
        if (!isHostName(domain)) fail(::domain, "must be a valid host name", ClientViolationCodes.INVALID_ENDPOINT)
        val isServiceValid = serviceName?.let { name -> '.' !in name && isHostName(name) } != false
        if (!isServiceValid) fail(::serviceName, "must be a valid label", ClientViolationCodes.INVALID_ENDPOINT)
        refreshInterval?.let { interval -> checkDuration(::refreshInterval, interval) }
    }

    /**
     * Shows the record name and the refresh interval.
     *
     * @return the lookup as text.
     * @since 1.0.0
     */
    override fun toString(): String = "DnsSrv(record=${SafeText.text(
        recordName,
    )}, refreshInterval=${refreshInterval ?: NONE})"

    private companion object {
        fun recordPrefix(isSecure: Boolean): String {
            if (isSecure) return "_etcd-client-ssl"
            return "_etcd-client"
        }
    }
}
