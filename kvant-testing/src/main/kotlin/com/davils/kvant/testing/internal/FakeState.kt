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

package com.davils.kvant.testing.internal

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.concurrency.Guard
import com.davils.kore.core.concurrency.guard
import com.davils.kvant.core.protocol.Message
import io.grpc.ServerCall
import kotlinx.io.bytestring.ByteString
import java.util.concurrent.CopyOnWriteArraySet
import kotlin.time.Duration
import kotlin.time.TimeSource

internal class FakeState(val version: String, time: TimeSource, memberCount: Int) {
    private val lock: Guard = guard()

    val store: FakeStore = FakeStore()
    val leases: FakeLeases = FakeLeases(time)
    val auth: FakeAuth = FakeAuth()
    val kv: FakeKv = FakeKv(this)
    val streams: MutableSet<FakeWatchStream> = CopyOnWriteArraySet()
    val keepAlives: MutableSet<ServerCall<Message, Message>> = CopyOnWriteArraySet()

    @Volatile
    var fragmentSize: Int = 0

    @Volatile
    var replayOffset: Long = 0L

    @Volatile
    var watchDelay: Duration = Duration.ZERO
    val members: MutableList<FakeMember> = MutableList(memberCount) { index -> memberAt(index) }
    val alarms: MutableList<Pair<Long, Long>> = mutableListOf()

    @Volatile
    var leader: Long = members.first().id

    fun <T> locked(block: () -> T): T = lock.locked(block)

    fun header(memberId: Long = leader): Message = headerOf(store.revision, memberId)

    fun write(block: (Long) -> Unit) {
        store.write(block)
    }

    fun published(events: List<FakeEvent>) {
        if (events.isEmpty()) return
        streams.forEach { stream -> stream.published(events) }
    }

    fun expireLeases() {
        val expired = leases.expired()
        expired.forEach { lease -> revoked(lease) }
    }

    fun revoked(lease: FakeLease) {
        val events = mutableListOf<FakeEvent>()
        store.write { at ->
            lease.keys.forEach { key ->
                events += store.delete(key = key, end = ByteString(), at = at)
            }
        }
        published(events)
    }

    companion object {
        private const val FIRST_ID: Long = 0x0AAA_0000_0000_0001L

        fun memberAt(index: Int): FakeMember = FakeMember(
            id = FIRST_ID + index,
            name = "member-$index",
            peerUrls = listOf("https://member-$index.etcd.test:2380"),
            clientUrls = listOf("https://member-$index.etcd.test:2379"),
            isLearner = false,
        )
    }
}
