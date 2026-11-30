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

package com.davils.kvant.core.internal.client

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.cluster.Cluster
import com.davils.kvant.core.cluster.Member
import com.davils.kvant.core.cluster.MemberAddResult
import com.davils.kvant.core.internal.mapping.malformed
import com.davils.kvant.core.protocol.Field
import com.davils.kvant.core.protocol.Message
import com.davils.kvant.core.protocol.message
import com.davils.kvant.core.protocol.schema.ClusterService
import com.davils.kvant.core.protocol.schema.MemberAddRequestMessage
import com.davils.kvant.core.protocol.schema.MemberAddResponseMessage
import com.davils.kvant.core.protocol.schema.MemberListRequestMessage
import com.davils.kvant.core.protocol.schema.MemberListResponseMessage
import com.davils.kvant.core.protocol.schema.MemberMessage
import com.davils.kvant.core.protocol.schema.MemberPromoteRequestMessage
import com.davils.kvant.core.protocol.schema.MemberPromoteResponseMessage
import com.davils.kvant.core.protocol.schema.MemberRemoveRequestMessage
import com.davils.kvant.core.protocol.schema.MemberRemoveResponseMessage
import com.davils.kvant.core.protocol.schema.MemberUpdateRequestMessage
import com.davils.kvant.core.protocol.schema.MemberUpdateResponseMessage

internal class ClusterClient(private val invoker: Invoker) : Cluster {
    override suspend fun members(isLinearizable: Boolean): List<Member> {
        val request = message(MemberListRequestMessage) { set(MemberListRequestMessage.LINEARIZABLE, isLinearizable) }
        val response = invoker.unary(UnaryCall(ClusterService.MEMBER_LIST, request, isWrite = false))
        return membersOf(response, MemberListResponseMessage.MEMBERS)
    }

    override suspend fun addMember(peerUrls: List<String>, isLearner: Boolean): MemberAddResult {
        val request = message(MemberAddRequestMessage) {
            addStrings(MemberAddRequestMessage.PEER_URLS, peerUrls)
            set(MemberAddRequestMessage.IS_LEARNER, isLearner)
        }
        val response = invoker.unary(UnaryCall(ClusterService.MEMBER_ADD, request, isWrite = true))
        val added = response.message(MemberAddResponseMessage.MEMBER) ?: malformed()
        return MemberAddResult(
            member = memberOf(added),
            membersValues = membersOf(response, MemberAddResponseMessage.MEMBERS),
        )
    }

    override suspend fun removeMember(id: Long): List<Member> {
        val request = message(MemberRemoveRequestMessage) { set(MemberRemoveRequestMessage.ID, id) }
        val response = invoker.unary(UnaryCall(ClusterService.MEMBER_REMOVE, request, isWrite = true))
        return membersOf(response, MemberRemoveResponseMessage.MEMBERS)
    }

    override suspend fun updateMember(id: Long, peerUrls: List<String>): List<Member> {
        val request = message(MemberUpdateRequestMessage) {
            set(MemberUpdateRequestMessage.ID, id)
            addStrings(MemberUpdateRequestMessage.PEER_URLS, peerUrls)
        }
        val response = invoker.unary(UnaryCall(ClusterService.MEMBER_UPDATE, request, isWrite = true))
        return membersOf(response, MemberUpdateResponseMessage.MEMBERS)
    }

    override suspend fun promoteMember(id: Long): List<Member> {
        val request = message(MemberPromoteRequestMessage) { set(MemberPromoteRequestMessage.ID, id) }
        val response = invoker.unary(UnaryCall(ClusterService.MEMBER_PROMOTE, request, isWrite = true))
        return membersOf(response, MemberPromoteResponseMessage.MEMBERS)
    }

    internal companion object {
        fun membersOf(response: Message, field: Field): List<Member> = response.messages(field).map(::memberOf)

        fun memberOf(message: Message): Member = Member(
            id = message.long(MemberMessage.ID),
            name = message.string(MemberMessage.NAME),
            peerUrlsValues = message.strings(MemberMessage.PEER_URLS),
            clientUrlsValues = message.strings(MemberMessage.CLIENT_URLS),
            isLearner = message.bool(MemberMessage.IS_LEARNER),
        )
    }
}
