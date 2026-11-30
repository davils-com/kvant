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

package com.davils.kvant.core.endpoint.internal

import com.davils.konnect.core.port.Port
import com.davils.konnect.internetprotocol.address.IpAddress
import com.davils.konnect.internetprotocol.address.Ipv6Address
import com.davils.kvant.core.Limits
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.endpoint.EndpointScheme

private const val MAX_HOST_LENGTH: Int = 253
private const val MAX_LABEL_LENGTH: Int = 63

internal fun parseEndpoint(text: String): Endpoint? {
    val isSized = text.isNotEmpty() && text.length <= Limits.MAX_ENDPOINT_LENGTH
    val scheme = EndpointScheme.entries.firstOrNull { candidate ->
        text.startsWith(
            candidate.prefix,
            ignoreCase = true,
        )
    }
    if (!isSized || scheme == null) return null
    val rest = text.substring(scheme.prefix.length).removeSuffix("/")
    return authorityOf(scheme, rest)
}

internal fun isHostName(text: String): Boolean {
    if (text.isEmpty() || text.length > MAX_HOST_LENGTH) return false
    val labels = text.split('.')
    val isNumeric = labels.last().all { character -> character in '0'..'9' }
    return !isNumeric && labels.all(::isLabel)
}

private fun authorityOf(scheme: EndpointScheme, authority: String): Endpoint? {
    val isBracketed = authority.startsWith("[")
    val hostEnd = hostEnd(authority, isBracketed)
    val bracket = isBracketed.compareTo(false)
    val host = hostOf(authority.substring(startIndex = bracket, endIndex = hostEnd.coerceAtLeast(bracket)), isBracketed)
    val port = portOf(authority.substring((hostEnd + bracket).coerceAtLeast(0)))
    if (hostEnd < 0 || host == null || port == null) return null
    return Endpoint(scheme = scheme, host = host, port = port)
}

private fun hostEnd(authority: String, isBracketed: Boolean): Int {
    if (isBracketed) return authority.indexOf(']')
    val colon = authority.indexOf(':')
    return colon.takeIf { it >= 0 } ?: authority.length
}

private fun hostOf(text: String, isBracketed: Boolean): String? {
    if (isBracketed) return Ipv6Address.parseOrNull(text)?.toString()
    val address = IpAddress.parseOrNull(text)?.toString()
    return address ?: text.lowercase().takeIf(::isHostName)
}

private fun portOf(text: String): Port? {
    if (text.isEmpty()) return Endpoint.DEFAULT_PORT
    val digits = text.removePrefix(":")
    val isDecimal = text.startsWith(":") && digits.isNotEmpty() && digits.all { character -> character in '0'..'9' }
    val port = digits.takeIf { isDecimal }?.let(Port::parseOrNull)
    return port?.takeIf { parsed -> parsed.value > 0 }
}

private fun isLabel(label: String): Boolean {
    val isSized = label.length in 1..MAX_LABEL_LENGTH
    val isBounded = isSized && label.first() != '-' && label.last() != '-'
    return isBounded && label.all { character -> character in 'a'..'z' || character in '0'..'9' || character == '-' }
}
