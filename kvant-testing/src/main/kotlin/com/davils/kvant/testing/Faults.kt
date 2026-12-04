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

package com.davils.kvant.testing

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.failure.StatusCode
import com.davils.kvant.testing.internal.FakeFailure
import com.davils.kvant.testing.internal.FakeState
import com.davils.kvant.testing.internal.FaultKind
import com.davils.kvant.testing.internal.FaultPlan
import com.davils.kvant.testing.internal.PlannedFailure
import io.grpc.Metadata
import io.grpc.Status
import kotlin.time.Duration

/**
 * The faults a [TestEtcd] injects, so tests can prove how a client copes with a failing cluster.
 *
 * A planned failure answers the next matching calls instead of the fake, on every member. Faults are safe to plan
 * from any thread.
 *
 * @since 1.0.0
 */
public class Faults internal constructor(private val state: FakeState, private val plan: FaultPlan) {
    /**
     * Answers the next calls with an error of etcd, such as `fail(ServerError.NO_LEADER, times = 2)`.
     *
     * @param error the error etcd answers with.
     * @param times how many calls fail, at least 1.
     * @param method the full name of the method that fails, such as `etcdserverpb.KV/Put`, or `null` for any.
     * @since 1.0.0
     */
    public fun fail(error: ServerError, times: Int = 1, method: String? = null) {
        plan.add(PlannedFailure(method, FakeFailure.of(error).status, times))
    }

    /**
     * Answers the next calls with a failure of the transport, such as [StatusCode.UNAVAILABLE] for a connection
     * that broke after the request was sent.
     *
     * @param code the gRPC code of the failure.
     * @param times how many calls fail, at least 1.
     * @param method the full name of the method that fails, or `null` for any.
     * @since 1.0.0
     */
    public fun failTransport(code: StatusCode, times: Int = 1, method: String? = null) {
        plan.add(PlannedFailure(method, Status.fromCodeValue(code.value), times))
    }

    /**
     * Answers the next calls with a message the client cannot read, as a broken or hostile member would.
     *
     * @param method the full name of the method that answers garbage, such as `etcdserverpb.KV/Range`.
     * @param times how many calls get garbage, at least 1.
     * @since 1.0.0
     */
    public fun corrupt(method: String, times: Int = 1) {
        plan.add(PlannedFailure(method = method, status = Status.OK, remaining = times, kind = FaultKind.CORRUPT))
    }

    /**
     * Never answers the next calls, so they run into their deadline.
     *
     * @param method the full name of the method that hangs.
     * @param times how many calls hang, at least 1.
     * @since 1.0.0
     */
    public fun hang(method: String, times: Int = 1) {
        plan.add(PlannedFailure(method = method, status = Status.OK, remaining = times, kind = FaultKind.HANG))
    }

    /**
     * Splits every watch response into fragments of the given number of events, as etcd does for large responses.
     *
     * @param events the events of one fragment, or `0` to stop fragmenting.
     * @since 1.0.0
     */
    public fun fragmentWatches(events: Int) {
        state.fragmentSize = events
    }

    /**
     * Makes a watch that starts at a revision replay one revision before it, as a member that lags behind may, so
     * clients prove that they drop the duplicates.
     *
     * @since 1.0.0
     */
    public fun replayEarlier() {
        state.replayOffset = 1L
    }

    /**
     * Compacts the history up to [revision], as the automatic compaction of etcd does, without a call of a client: a
     * read or a watch at an older revision fails with [com.davils.kvant.core.failure.EtcdFailure.Compacted]. Watches
     * that are already open are not affected.
     *
     * @param revision the oldest revision to keep, from 1 to the current revision.
     * @throws IllegalArgumentException if the revision is not positive or lies past the current revision.
     * @since 1.2.0
     */
    public fun compact(revision: Long) {
        state.locked {
            require(revision in 1L..state.store.revision) { "A compaction must lie in 1..the current revision" }
            state.store.compact(revision)
        }
    }

    /**
     * Delays every message that a watch stream sends, in order, by [duration], as a member whose watches lag behind
     * its writes; messages keep their order on each stream and a notification of progress never overtakes a change.
     *
     * @param duration the delay of each message, or [Duration.ZERO] to send the messages planned from now on at once.
     * @throws IllegalArgumentException if the duration is negative.
     * @since 1.2.0
     */
    public fun delayWatch(duration: Duration) {
        require(!duration.isNegative()) { "A delay of watches must not be negative" }
        state.watchDelay = duration
    }

    /**
     * Makes the cluster lose its leader, so every call that requires one is refused, until [electLeader].
     *
     * @since 1.0.0
     */
    public fun loseLeader() {
        state.leader = 0L
    }

    /**
     * Makes the first member the leader again.
     *
     * @since 1.0.0
     */
    public fun electLeader() {
        state.leader = state.members.first().id
    }

    /**
     * Invalidates every token issued so far, as a restart of etcd or an expiry does.
     *
     * @since 1.0.0
     */
    public fun expireTokens() {
        state.locked { state.auth.expireTokens() }
    }

    /**
     * Raises the alarm NOSPACE on the first member.
     *
     * @since 1.0.0
     */
    public fun raiseNoSpace() {
        state.locked { state.alarms += state.members.first().id to 1L }
    }

    /**
     * Breaks every open watch and keepalive stream, as a lost connection does.
     *
     * @since 1.0.0
     */
    public fun breakStreams() {
        state.streams.forEach { stream -> stream.closed(Status.UNAVAILABLE) }
        state.streams.clear()
        val calls = state.keepAlives.toList()
        state.keepAlives.clear()
        calls.forEach { call -> call.close(Status.UNAVAILABLE, Metadata()) }
    }

    /**
     * Forgets every planned failure.
     *
     * @since 1.0.0
     */
    public fun clear() {
        plan.clear()
    }
}
