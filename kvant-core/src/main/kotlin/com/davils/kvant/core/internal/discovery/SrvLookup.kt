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

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.util.Hashtable
import javax.naming.Context
import javax.naming.NamingException
import javax.naming.directory.Attributes
import javax.naming.directory.InitialDirContext

private const val FACTORY: String = "com.sun.jndi.dns.DnsContextFactory"
private const val PROVIDER: String = "dns:"
private const val SRV: String = "SRV"

internal fun interface SrvLookup {
    suspend fun answers(name: String): List<String>?

    companion object {
        fun jndi(dispatcher: CoroutineDispatcher): SrvLookup = SrvLookup { name ->
            withContext(
                dispatcher,
            ) { resolved(name) }
        }

        private fun resolved(name: String): List<String>? {
            val environment = Hashtable<String, String>()
            environment[Context.INITIAL_CONTEXT_FACTORY] = FACTORY
            environment[Context.PROVIDER_URL] = PROVIDER
            return try {
                val context = InitialDirContext(environment)
                try {
                    recordsOf(context.getAttributes(name, arrayOf(SRV)))
                } finally {
                    context.close()
                }
            } catch (expectedFailure: NamingException) {
                null
            }
        }
    }
}

internal fun recordsOf(attributes: Attributes): List<String> {
    val records = attributes.get(SRV) ?: return emptyList()
    return records.all.toList().map(Any::toString)
}
