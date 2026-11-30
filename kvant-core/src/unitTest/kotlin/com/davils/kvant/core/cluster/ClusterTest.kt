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

import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.failure.ServerError
import com.davils.kvant.core.fixture.withEtcd
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class ClusterTest : FunSpec({
    test("the membership is listed, grown, changed and shrunk") {
        withEtcd(options = { members = 3 }) { _, client ->
            val members = client.cluster.members()
            members.size shouldBe 3
            members.all(Member::isStarted) shouldBe true
            client.cluster.members(isLinearizable = false).size shouldBe 3
            val added = client.cluster.addMember(listOf("https://new.test:2380"), isLearner = true)
            added.member.isLearner shouldBe true
            added.member.isStarted shouldBe false
            added.members.size shouldBe 4
            client.cluster
                .updateMember(added.member.id, listOf("https://moved.test:2380"))
                .first { it.id == added.member.id }
                .peerUrls shouldBe listOf("https://moved.test:2380")
            client.cluster
                .promoteMember(added.member.id)
                .first { it.id == added.member.id }
                .isLearner shouldBe false
            val promotedAgain = shouldThrow<EtcdException> { client.cluster.promoteMember(added.member.id) }
            (promotedAgain.failure as EtcdFailure.Server).error shouldBe ServerError.MEMBER_NOT_LEARNER
            client.cluster.removeMember(added.member.id).size shouldBe 3
            val missing = shouldThrow<EtcdException> { client.cluster.removeMember(added.member.id) }
            (missing.failure as EtcdFailure.Server).error shouldBe ServerError.MEMBER_NOT_FOUND
            val again = client.cluster.members()
            members.first() shouldBe again.first()
            members.first().hashCode() shouldBe again.first().hashCode()
            members.first().toString() shouldContain "member-0"
            added.toString() shouldContain "MemberAddResult"
        }
    }
})
