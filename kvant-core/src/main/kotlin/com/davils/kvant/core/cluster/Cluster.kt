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

package com.davils.kvant.core.cluster

/**
 * The membership of the cluster.
 *
 * A change of the membership is a write: it is never sent twice, and an unknown outcome fails with
 * [com.davils.kvant.core.failure.EtcdFailure.OutcomeUnknown]. Every function is safe to call from any number of
 * coroutines at once and throws [com.davils.kvant.core.failure.EtcdException] when it fails.
 *
 * @since 1.0.0
 */
public interface Cluster {
    /**
     * Lists the members.
     *
     * @param isLinearizable whether the list is read through the leader, so it is current; available since etcd 3.5.
     * @return the members.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun members(isLinearizable: Boolean = true): List<Member>

    /**
     * Adds a member, which joins the cluster once it starts with the peer URLs.
     *
     * @param peerUrls the URLs the other members reach the new member at.
     * @param isLearner whether the member joins as a learner, which does not vote until it is promoted.
     * @return the new member and the members after the change.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun addMember(peerUrls: List<String>, isLearner: Boolean = false): MemberAddResult

    /**
     * Removes a member.
     *
     * @param id the ID of the member.
     * @return the members after the change.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun removeMember(id: Long): List<Member>

    /**
     * Changes the peer URLs of a member.
     *
     * @param id the ID of the member.
     * @param peerUrls the new peer URLs.
     * @return the members after the change.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun updateMember(id: Long, peerUrls: List<String>): List<Member>

    /**
     * Promotes a learner that is in sync with the leader to a voting member.
     *
     * @param id the ID of the learner.
     * @return the members after the change.
     * @throws com.davils.kvant.core.failure.EtcdException if the call fails.
     * @since 1.0.0
     */
    public suspend fun promoteMember(id: Long): List<Member>
}
