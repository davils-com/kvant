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

import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.fixture.withEtcd
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.flow.toList
import kotlinx.io.bytestring.ByteString

class MaintenanceTest : FunSpec({
    test("the status of every member is read") {
        withEtcd(options = { members = 2 }) { etcd, client ->
            val status = client.maintenance.status(etcd.members.last().endpoint)
            status.version shouldBe "3.7.4"
            status.hasLeader shouldBe true
            status.header.memberId shouldBe etcd.members.last().id
            status.errors shouldBe emptyList()
            status.isLearner shouldBe false
            status.toString() shouldContain "ServerStatus"
            client.maintenance.status().leader shouldBe etcd.members.first().id
        }
    }

    test("alarms are listed and disarmed") {
        withEtcd { etcd, client ->
            client.maintenance.alarms() shouldBe emptyList()
            etcd.faults.raiseNoSpace()
            val alarm = client.maintenance.alarms().single()
            alarm.type shouldBe AlarmType.NOSPACE
            alarm.memberId shouldBe etcd.members.first().id
            client.maintenance.disarm(alarm) shouldContainExactly listOf(alarm)
            client.maintenance.alarms() shouldBe emptyList()
        }
    }

    test("members are defragmented, hashed and handed the leadership") {
        withEtcd(options = { members = 2 }) { etcd, client ->
            val endpoint = etcd.members.first().endpoint
            client.maintenance.defragment(endpoint)
            client.kv.put(key = "/h".bytes, value = "1".bytes)
            val hash = client.maintenance.hashKv(endpoint)
            hash.hashRevision shouldNotBe 0L
            hash.compactRevision shouldBe 0L
            hash.hash shouldNotBe -1L
            client.maintenance.moveLeader(etcd.members.last().id)
            client.maintenance.status().leader shouldBe etcd.members.last().id
            client.maintenance.downgrade(DowngradeAction.VALIDATE, "3.6") shouldBe "3.6"
        }
    }

    test("a snapshot is streamed and checked against its digest") {
        withEtcd { _, client ->
            repeat(50) { index -> client.kv.put(key = "/snap/$index".bytes, value = ByteString(ByteArray(512))) }
            val chunks = client.maintenance.snapshot().toList()
            chunks.size shouldNotBe 0
        }
    }

    test("a snapshot larger than the limit fails") {
        withEtcd(configure = { limits { maxSnapshotBytes = 16L } }) { _, client ->
            client.kv.put(key = "/snap".bytes, value = "1".bytes)
            val failure = shouldThrow<EtcdException> { client.maintenance.snapshot().toList() }
            failure.failure shouldBe EtcdFailure.Malformed
        }
    }
})
