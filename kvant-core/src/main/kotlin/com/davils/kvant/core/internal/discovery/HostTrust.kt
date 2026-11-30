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

package com.davils.kvant.core.internal.discovery

import com.davils.konnect.internetprotocol.address.IpAddress
import com.davils.kvant.core.endpoint.Discovery
import com.davils.kvant.core.endpoint.Endpoint

private const val MIN_DOMAIN_LABELS: Int = 2

internal class HostTrust(discovery: Discovery) {
    private val seeds: Set<String> = discovery.endpoints.map(Endpoint::host).toSet()
    private val domains: Set<String> = seeds.mapNotNull(::parentOf).toSet() + listOfNotNull(discovery.dnsSrv?.domain)
    private val isIpCluster: Boolean = seeds.any(::isIp)

    fun allows(host: String): Boolean {
        val isWithinDomain = domains.any { domain -> isWithin(host, domain) }
        val isIpMember = isIpCluster && isIp(host)
        return host in seeds || isWithinDomain || isIpMember
    }

    companion object {
        fun isWithin(host: String, domain: String): Boolean = host == domain || host.endsWith(".$domain")

        private fun isIp(host: String): Boolean = IpAddress.parseOrNull(host) != null

        private fun parentOf(host: String): String? {
            val parent = host.substringAfter('.', missingDelimiterValue = "")
            val labels = parent.split('.').count { label -> label.isNotEmpty() }
            return parent.takeIf { labels >= MIN_DOMAIN_LABELS && !isIp(host) }
        }
    }
}
