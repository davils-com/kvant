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

import com.davils.kvant.core.cluster.Cluster
import com.davils.kvant.core.cluster.Member
import com.davils.kvant.core.endpoint.Discovery
import com.davils.kvant.core.endpoint.DnsSrv
import com.davils.kvant.core.endpoint.Endpoint
import com.davils.kvant.core.endpoint.MemberSync
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.internal.client.Reporter
import com.davils.kvant.core.internal.transport.EndpointPool
import com.davils.kvant.core.telemetry.ClientEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val LOOP: String = "discovery"

internal class Discoverer(
    private val discovery: Discovery,
    private val pool: EndpointPool,
    private val cluster: Cluster,
    private val reporter: Reporter,
    private val lookup: SrvLookup,
) {
    private val isSecure: Boolean = discovery.isSecure
    private val trust: HostTrust = HostTrust(discovery)

    fun start(scope: CoroutineScope) {
        pool.replace(discovery.endpoints)
        discovery.dnsSrv?.let { lookup -> scope.launch { reporter.guarded(LOOP) { looked(lookup) } } }
        discovery.memberSync?.let { sync -> scope.launch { reporter.guarded(LOOP) { synced(sync) } } }
    }

    suspend fun refreshFromDns(lookup: DnsSrv): Boolean {
        val answers = this.lookup.answers(lookup.recordName)
        val found = answers?.let { records -> endpointsOf(lookup, records) } ?: return false
        return changed(discovery.endpoints + found)
    }

    suspend fun refreshFromMembers(): Boolean {
        val members = try {
            cluster.members()
        } catch (_: EtcdException) {
            return false
        }
        val urls = members.filter(::isServing).flatMap(Member::clientUrls)
        val endpoints = urls.mapNotNull(Endpoint::parseOrNull)
        val trusted = endpoints.filter { endpoint -> endpoint.isSecure == isSecure && trust.allows(endpoint.host) }
        return changed(discovery.endpoints + trusted)
    }

    private suspend fun looked(lookup: DnsSrv) {
        refreshFromDns(lookup)
        val interval = lookup.refreshInterval ?: return
        while (true) {
            delay(interval)
            refreshFromDns(lookup)
        }
    }

    private suspend fun synced(sync: MemberSync) {
        while (true) {
            delay(sync.interval)
            refreshFromMembers()
        }
    }

    private fun changed(endpoints: List<Endpoint>): Boolean {
        if (!pool.replace(endpoints.distinct())) return false
        val current = pool.endpoints
        reporter.publish { ClientEvent.EndpointsChanged(reporter.client, current) }
        reporter.log.endpointsChanged(current)
        return true
    }

    private companion object {
        fun isServing(member: Member): Boolean = member.isStarted && !member.isLearner
    }
}
