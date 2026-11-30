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

import com.davils.konnect.core.port.Port
import com.davils.kvant.core.Limits
import com.davils.kvant.core.endpoint.DnsSrv
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.endpoint.EndpointScheme
import com.davils.kvant.core.endpoint.internal.isHostName

private const val FIELDS: Int = 4
private const val MAX_UNSIGNED_SHORT: Int = 65_535
private const val MAX_RECORD_LENGTH: Int = 512

private val ORDER: Comparator<SrvRecord> = compareBy<SrvRecord> { record -> record.priority }
    .thenByDescending { record -> record.weight }

internal fun parseSrv(text: String): SrvRecord? {
    val parts = text.trim().split(' ')
    if (text.length > MAX_RECORD_LENGTH || parts.size != FIELDS) return null
    val leading = parts.take(FIELDS - 1)
    val numbers = leading.mapNotNull(::unsignedShortOf)
    val last = parts.last()
    val target = last.lowercase().removeSuffix(".")
    val isValid = numbers.size == FIELDS - 1 && isHostName(target)
    return numbers.takeIf { isValid }?.let { (priority, weight, port) ->
        SrvRecord(
            priority = priority,
            weight = weight,
            port = port,
            target = target,
        )
    }
}

internal fun endpointsOf(lookup: DnsSrv, answers: List<String>): List<Endpoint>? {
    val records = answers.take(Limits.MAX_ENDPOINTS + 1).mapNotNull(::parseSrv)
    val isWithinDomain = records.all { record -> HostTrust.isWithin(host = record.target, domain = lookup.domain) }
    val isComplete = answers.size <= Limits.MAX_ENDPOINTS && records.size == answers.size
    val isValid = isComplete && isWithinDomain && records.none { it.port == 0 }
    if (!isValid) return null
    val scheme = EndpointScheme.HTTPS.takeIf { lookup.isSecure } ?: EndpointScheme.HTTP
    return records.sortedWith(ORDER).map { record -> Endpoint.of(scheme, record.target, Port(record.port)) }
}

private fun unsignedShortOf(text: String): Int? = text.toIntOrNull()?.takeIf { number ->
    number in 0..MAX_UNSIGNED_SHORT
}
