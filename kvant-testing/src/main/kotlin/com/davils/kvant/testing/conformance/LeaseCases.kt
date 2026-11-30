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

package com.davils.kvant.testing.conformance

import com.davils.kvant.core.failure.ServerError
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private const val CHOSEN_ID: Long = 0x7E57_0000_0000L
private const val ID_MASK: Long = 0xFFFF_FFFFL
private val LONG_TTL = 60.seconds
private val SHORT_TTL = 3.seconds

internal val LEASE_CASES: List<ConformanceCase> = listOf(
    ConformanceCase("a lease holds its keys until it is revoked") {
        val leases = space.leases
        val lease = leases.grant(LONG_TTL)
        expectEqual(actual = lease.ttl, expected = LONG_TTL, what = "the granted time to live")
        kv.put(key = key("l"), value = value("1")) { this.lease = lease.id }
        val alive = leases.timeToLive(lease.id, isKeysReturned = true)
        expectAbove(actual = alive.remaining, floor = Duration.ZERO, what = "the time left")
        expectEqual(actual = alive.granted, expected = LONG_TTL, what = "the granted time to live")
        expectEqual(actual = alive.keys, expected = listOf(key("l")), what = "the keys of the lease")
        expect(isMet = lease.id in leases.leases(), what = "the lease to be listed")
        expectAbove(actual = leases.keepAliveOnce(lease.id), floor = Duration.ZERO, what = "the time of a renewal")
        leases.revoke(lease.id)
        expectEqual(actual = countOf("l"), expected = 0L, what = "the keys left after the revocation")
        expect(isMet = leases.timeToLive(lease.id).isExpired, what = "a revoked lease to be expired")
        expectServerError(ServerError.LEASE_NOT_FOUND) { leases.revoke(lease.id) }
    },
    ConformanceCase("a lease is kept alive by its stream") {
        val leases = space.leases
        val lease = leases.grant(SHORT_TTL)
        val renewals = leases.keepAlive(lease.id)
        val kept = patiently { renewals.take(2).toList() }
        expectAbove(actual = kept.min(), floor = Duration.ZERO, what = "the time of every renewal")
        leases.revoke(lease.id)
    },
    ConformanceCase("a lease of a chosen id is granted with that id") {
        val leases = space.leases
        val offset = tag.hashCode().toLong() and ID_MASK
        val chosen = leases.grant(LONG_TTL, id = CHOSEN_ID + offset)
        expectEqual(actual = leases.timeToLive(chosen.id).id, expected = chosen.id, what = "the id of the lease")
        expectServerError(ServerError.LEASE_EXISTS) { leases.grant(LONG_TTL, id = chosen.id) }
        leases.revoke(chosen.id)
    },
)
