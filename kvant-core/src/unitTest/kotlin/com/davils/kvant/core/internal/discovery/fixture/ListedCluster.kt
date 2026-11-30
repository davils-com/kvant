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

package com.davils.kvant.core.internal.discovery.fixture

import com.davils.kvant.core.cluster.Cluster
import com.davils.kvant.core.cluster.Member
import com.davils.kvant.core.cluster.MemberAddResult
import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure

class ListedCluster(private val clientUrls: List<String>) : Cluster {
    override suspend fun members(isLinearizable: Boolean): List<Member> = clientUrls.mapIndexed { index, url ->
        Member(
            id = index + 1L,
            name = "member-$index",
            peerUrlsValues = emptyList(),
            clientUrlsValues = listOf(url),
            isLearner = false,
        )
    }

    override suspend fun addMember(peerUrls: List<String>, isLearner: Boolean): MemberAddResult = unused()

    override suspend fun removeMember(id: Long): List<Member> = unused()

    override suspend fun updateMember(id: Long, peerUrls: List<String>): List<Member> = unused()

    override suspend fun promoteMember(id: Long): List<Member> = unused()

    private fun unused(): Nothing = throw EtcdException(EtcdFailure.Closed)
}
