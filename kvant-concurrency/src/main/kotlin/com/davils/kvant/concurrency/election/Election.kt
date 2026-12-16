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

package com.davils.kvant.concurrency.election

import com.davils.kvant.concurrency.CoordinationException
import com.davils.kvant.concurrency.CoordinationFailure
import com.davils.kvant.concurrency.Session
import com.davils.kvant.concurrency.internal.CoordinationLog
import com.davils.kvant.concurrency.internal.CreatedKey
import com.davils.kvant.concurrency.internal.awaitEarlierDeleted
import com.davils.kvant.concurrency.internal.awaitPut
import com.davils.kvant.concurrency.internal.checkStillOwned
import com.davils.kvant.concurrency.internal.firstAt
import com.davils.kvant.concurrency.internal.keyOf
import com.davils.kvant.concurrency.internal.leaseName
import com.davils.kvant.concurrency.internal.oldest
import com.davils.kvant.concurrency.internal.withdrawingOnFailure
import com.davils.kvant.core.watch.WatchEventType
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.withContext
import kotlinx.io.bytestring.ByteString

private const val ELECTION: String = "election"

/**
 * An election of a leader among every client of etcd, as etcd's own `concurrency.Election` holds it.
 *
 * Each candidate writes a key under the prefix with the lease of its session; the key with the lowest creation
 * revision leads. A leader that loses its session loses the lead.
 *
 * @since 1.0.0
 */
public class Election internal constructor(private val session: Session, prefix: String) {
    private val candidates: ByteString = keyOf(prefix, "")
    private val key: ByteString = keyOf(prefix, leaseName(session.lease))
    private val log: CoordinationLog = CoordinationLog(session.namespace, ELECTION)

    @Volatile
    private var lead: CreatedKey? = null

    /**
     * Whether this candidate won the election and has not resigned, as far as it knows.
     *
     * @since 1.0.0
     */
    public val isLeader: Boolean get() = lead != null

    /**
     * Stands for election with [value] and waits until this candidate leads.
     *
     * A cancelled campaign withdraws the candidate again.
     *
     * @param value what the candidate proclaims once it leads.
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun campaign(value: ByteString) {
        val namespace = session.namespace
        val won = withdrawingOnFailure(withdraw = { namespace.kv.delete(key) }) {
            val result = namespace.kv.txn {
                whenever { createRevision(key) eq 0L }
                then { put(key = key, value = value) { lease = session.lease } }
                otherwise { get(key) }
            }
            val existing = result.takeUnless { it.isSucceeded }?.firstAt(index = 0)
            val revision = existing?.createRevision ?: result.header.revision
            val candidate = CreatedKey(key, revision)
            if (existing != null && existing.value != value) proclaimed(candidate, value)
            namespace.awaitEarlierDeleted(candidates, before = revision - 1)
            namespace.checkStillOwned(key)
            candidate
        }
        lead = won
        log.elected(lease = session.lease, revision = won.revision)
    }

    /**
     * Proclaims a new value while this candidate leads.
     *
     * @param value the new value.
     * @throws CoordinationException with [CoordinationFailure.NotLeader] if this candidate does not lead.
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun proclaim(value: ByteString) {
        val current = lead ?: throw CoordinationException(CoordinationFailure.NotLeader)
        proclaimed(current, value)
    }

    /**
     * Gives up the lead, if this candidate has it.
     *
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun resign() {
        val (key, revision) = lead ?: return
        withContext(NonCancellable) {
            session.namespace.kv.txn {
                whenever { createRevision(key) eq revision }
                then { delete(key) }
            }
        }
        lead = null
        log.resigned(session.lease)
    }

    /**
     * Reads the current leader.
     *
     * @return the leader, or `null` while nobody leads.
     * @throws com.davils.kvant.core.failure.EtcdException if etcd fails.
     * @since 1.0.0
     */
    public suspend fun leader(): Leader? {
        val [current, _] = session.namespace.oldest(candidates)
        return current?.let(Leader::of)
    }

    /**
     * Follows the leader: emits the current one and every new leader or new value after it, until the collector
     * stops.
     *
     * @return the leaders as they change.
     * @since 1.0.0
     */
    public fun observe(): Flow<Leader> = flow {
        var last: Leader? = null
        while (true) {
            val [current, revision] = session.namespace.oldest(candidates)
            if (current == null) {
                session.namespace.awaitPut(candidates, revision + 1)
                continue
            }
            val responses = session.namespace.watcher.watch(current.key) { startRevision = revision + 1 }
            val events = responses.transform { response -> response.events.forEach { event -> emit(event) } }
            val leaders = flow {
                emit(Leader.of(current))
                events.takeWhile { event -> event.type == WatchEventType.PUT }.collect { event ->
                    emit(
                        Leader.of(event.kv),
                    )
                }
            }
            leaders.collect { leader ->
                if (leader != last) emit(leader)
                last = leader
            }
        }
    }

    /**
     * Shows the election by whether this candidate leads.
     *
     * @return the election as text.
     * @since 1.0.0
     */
    override fun toString(): String = "Election(isLeader=$isLeader)"

    private suspend fun proclaimed(candidate: CreatedKey, value: ByteString) {
        val result = session.namespace.kv.txn {
            whenever { createRevision(candidate.key) eq candidate.revision }
            then { put(key = candidate.key, value = value) { lease = session.lease } }
        }
        if (result.isSucceeded) return
        lead = null
        throw CoordinationException(CoordinationFailure.NotLeader)
    }
}
