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

package com.davils.kvant.testing.internal

import com.davils.kvant.core.failure.ServerError
import kotlinx.io.bytestring.ByteString
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

private const val MAX_TTL: Long = 9_000_000_000L

internal class FakeLeases(private val time: TimeSource) {
    private val leases: MutableMap<Long, FakeLease> = mutableMapOf()
    private var lastId: Long = 0x7000L

    val ids: List<Long> get() = leases.keys.sorted()

    fun grant(ttl: Long, requested: Long): FakeLease {
        if (ttl > MAX_TTL) throw FakeFailure.of(ServerError.LEASE_TTL_TOO_LARGE)
        if (leases.containsKey(requested)) throw FakeFailure.of(ServerError.LEASE_EXISTS)
        lastId += 1
        val id = requested.takeIf { it != 0L } ?: lastId
        val lease = FakeLease(id, ttl.coerceAtLeast(1L), time.markNow() + ttl.coerceAtLeast(1L).seconds)
        leases[id] = lease
        return lease
    }

    fun find(id: Long): FakeLease? = leases[id]

    fun renew(id: Long): FakeLease? {
        val lease = leases[id] ?: return null
        lease.expiresAt = time.markNow() + lease.granted.seconds
        return lease
    }

    fun remove(id: Long): FakeLease? = leases.remove(id)

    fun attach(id: Long, key: ByteString) {
        if (id == 0L) return
        val lease = leases[id] ?: throw FakeFailure.of(ServerError.LEASE_NOT_FOUND)
        lease.keys += key
    }

    fun detach(id: Long, key: ByteString) {
        leases[id]?.run { keys.remove(key) }
    }

    fun expired(): List<FakeLease> {
        val gone = leases.values.filter { lease -> lease.expiresAt.hasPassedNow() }
        gone.forEach { lease -> leases.remove(lease.id) }
        return gone
    }
}
