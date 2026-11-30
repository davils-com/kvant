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

package com.davils.kvant.core.maintenance

import com.davils.kvant.core.endpoint.Endpoint
import kotlinx.coroutines.flow.Flow
import kotlinx.io.bytestring.ByteString

/**
 * The maintenance of the members: status, alarms, defragmentation, hashes, snapshots, leadership and downgrades.
 *
 * A function that concerns one member takes its endpoint, or `null` for whichever member the client picks. Every
 * function is safe to call from any number of coroutines at once and throws
 * [com.davils.kvant.core.failure.EtcdException] when it fails.
 *
 * @since 1.0.0
 */
public interface Maintenance {
    /**
     * Reads the state of a member.
     *
     * @param endpoint the member, or `null` for any.
     * @return the state.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun status(endpoint: Endpoint? = null): ServerStatus

    /**
     * Lists the alarms that are raised in the cluster.
     *
     * @return the alarms.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun alarms(): List<Alarm>

    /**
     * Disarms an alarm, such as [AlarmType.NOSPACE] after the database was compacted and defragmented.
     *
     * @param alarm the alarm to disarm.
     * @return the alarms that were disarmed.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun disarm(alarm: Alarm): List<Alarm>

    /**
     * Defragments the database of a member, which blocks the member while it runs.
     *
     * @param endpoint the member.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun defragment(endpoint: Endpoint)

    /**
     * Hashes the key-value store of a member up to a revision, to compare the members.
     *
     * @param endpoint the member.
     * @param revision the revision to hash up to, or `0` for the latest.
     * @return the hash.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun hashKv(endpoint: Endpoint, revision: Long = 0L): HashKvResult

    /**
     * Streams a snapshot of the database of a member, in chunks, as a cold flow.
     *
     * The flow fails with [com.davils.kvant.core.failure.EtcdException] when the snapshot exceeds the limit of the
     * client or when the SHA-256 that etcd appends does not match the bytes, so a collector that writes the chunks to a
     * file must discard the file when the flow fails.
     *
     * @param endpoint the member, or `null` for any.
     * @return the chunks of the snapshot, the checksum included.
     * @since 1.0.0
     */
    public fun snapshot(endpoint: Endpoint? = null): Flow<ByteString>

    /**
     * Hands the leadership to another member.
     *
     * @param targetId the ID of the member that becomes the leader.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun moveLeader(targetId: Long)

    /**
     * Validates, starts or cancels a downgrade of the cluster.
     *
     * @param action what to do.
     * @param version the target version, such as `3.5`; ignored by [DowngradeAction.CANCEL].
     * @return the version of the cluster etcd reports.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun downgrade(action: DowngradeAction, version: String): String
}
