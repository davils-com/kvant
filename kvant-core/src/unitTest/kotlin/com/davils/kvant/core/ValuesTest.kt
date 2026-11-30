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

package com.davils.kvant.core

import com.davils.kvant.core.auth.AuthStatus
import com.davils.kvant.core.auth.Permission
import com.davils.kvant.core.auth.PermissionType
import com.davils.kvant.core.cluster.Member
import com.davils.kvant.core.cluster.MemberAddResult
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.kv.DeleteResult
import com.davils.kvant.core.kv.GetResult
import com.davils.kvant.core.kv.KeyValue
import com.davils.kvant.core.kv.PutResult
import com.davils.kvant.core.kv.ResponseHeader
import com.davils.kvant.core.lease.LeaseGrant
import com.davils.kvant.core.lease.LeaseTimeToLive
import com.davils.kvant.core.maintenance.Alarm
import com.davils.kvant.core.maintenance.AlarmType
import com.davils.kvant.core.maintenance.DatabaseUsage
import com.davils.kvant.core.maintenance.HashKvResult
import com.davils.kvant.core.maintenance.RaftProgress
import com.davils.kvant.core.maintenance.ServerStatus
import com.davils.kvant.core.txn.OperationResult
import com.davils.kvant.core.txn.TxnResult
import com.davils.kvant.core.watch.WatchEvent
import com.davils.kvant.core.watch.WatchEventType
import com.davils.kvant.core.watch.WatchResponse
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import kotlin.time.Duration.Companion.seconds

private val HEADER: ResponseHeader = ResponseHeader(clusterId = 1L, memberId = 1L, revision = 1L, raftTerm = 1L)
private val OTHER_HEADER: ResponseHeader = ResponseHeader(clusterId = 1L, memberId = 1L, revision = 2L, raftTerm = 1L)
private val KEY_VALUE: KeyValue = KeyValue(
    key = "k".bytes,
    value = "v".bytes,
    createRevision = 1L,
    modRevision = 1L,
    version = 1L,
    lease = 0L,
)
private val OTHER_KEY_VALUE: KeyValue = KeyValue(
    key = "o".bytes,
    value = "v".bytes,
    createRevision = 1L,
    modRevision = 1L,
    version = 1L,
    lease = 0L,
)
private val EVENT: WatchEvent = WatchEvent(type = WatchEventType.PUT, kv = KEY_VALUE, previous = null)
private val MEMBER: Member = Member(
    id = 1L,
    name = "m",
    peerUrlsValues = emptyList(),
    clientUrlsValues = emptyList(),
    isLearner = false,
)
private val OTHER_MEMBER: Member = Member(
    id = 2L,
    name = "m",
    peerUrlsValues = emptyList(),
    clientUrlsValues = emptyList(),
    isLearner = false,
)
private val DATABASE: DatabaseUsage = DatabaseUsage(size = 1L, inUse = 1L, quota = 1L)
private val OTHER_DATABASE: DatabaseUsage = DatabaseUsage(size = 2L, inUse = 1L, quota = 1L)
private val RAFT: RaftProgress = RaftProgress(index = 1L, term = 1L, appliedIndex = 1L)
private val OTHER_RAFT: RaftProgress = RaftProgress(index = 2L, term = 1L, appliedIndex = 1L)
private val OPERATION: OperationResult = OperationResult.Put(PutResult(header = HEADER, previous = null))

class ValuesTest : FunSpec({
    test("ResponseHeader compares every property") {
        val base = ResponseHeader(clusterId = 1L, memberId = 1L, revision = 1L, raftTerm = 1L)
        base shouldBe ResponseHeader(clusterId = 1L, memberId = 1L, revision = 1L, raftTerm = 1L)
        base.hashCode() shouldBe ResponseHeader(clusterId = 1L, memberId = 1L, revision = 1L, raftTerm = 1L).hashCode()
        base.toString() shouldContain "ResponseHeader("
        base.equals("text") shouldBe false
        base shouldNotBe ResponseHeader(clusterId = 2L, memberId = 1L, revision = 1L, raftTerm = 1L)
        base shouldNotBe ResponseHeader(clusterId = 1L, memberId = 2L, revision = 1L, raftTerm = 1L)
        base shouldNotBe ResponseHeader(clusterId = 1L, memberId = 1L, revision = 2L, raftTerm = 1L)
        base shouldNotBe ResponseHeader(clusterId = 1L, memberId = 1L, revision = 1L, raftTerm = 2L)
    }

    test("KeyValue compares every property") {
        val base = KeyValue(
            key = "a".bytes,
            value = "a".bytes,
            createRevision = 1L,
            modRevision = 1L,
            version = 1L,
            lease = 1L,
        )
        base shouldBe KeyValue(
            key = "a".bytes,
            value = "a".bytes,
            createRevision = 1L,
            modRevision = 1L,
            version = 1L,
            lease = 1L,
        )
        base.hashCode() shouldBe KeyValue(
            key = "a".bytes,
            value = "a".bytes,
            createRevision = 1L,
            modRevision = 1L,
            version = 1L,
            lease = 1L,
        ).hashCode()
        base.toString() shouldContain "KeyValue("
        base.equals("text") shouldBe false
        base shouldNotBe KeyValue(
            key = "b".bytes,
            value = "a".bytes,
            createRevision = 1L,
            modRevision = 1L,
            version = 1L,
            lease = 1L,
        )
        base shouldNotBe KeyValue(
            key = "a".bytes,
            value = "b".bytes,
            createRevision = 1L,
            modRevision = 1L,
            version = 1L,
            lease = 1L,
        )
        base shouldNotBe KeyValue(
            key = "a".bytes,
            value = "a".bytes,
            createRevision = 2L,
            modRevision = 1L,
            version = 1L,
            lease = 1L,
        )
        base shouldNotBe KeyValue(
            key = "a".bytes,
            value = "a".bytes,
            createRevision = 1L,
            modRevision = 2L,
            version = 1L,
            lease = 1L,
        )
        base shouldNotBe KeyValue(
            key = "a".bytes,
            value = "a".bytes,
            createRevision = 1L,
            modRevision = 1L,
            version = 2L,
            lease = 1L,
        )
        base shouldNotBe KeyValue(
            key = "a".bytes,
            value = "a".bytes,
            createRevision = 1L,
            modRevision = 1L,
            version = 1L,
            lease = 2L,
        )
    }

    test("GetResult compares every property") {
        val base = GetResult(header = HEADER, kvsValues = emptyList(), hasMore = false, count = 1L)
        base shouldBe GetResult(header = HEADER, kvsValues = emptyList(), hasMore = false, count = 1L)
        base.hashCode() shouldBe GetResult(
            header = HEADER,
            kvsValues = emptyList(),
            hasMore = false,
            count = 1L,
        ).hashCode()
        base.toString() shouldContain "GetResult("
        base.equals("text") shouldBe false
        base shouldNotBe GetResult(header = OTHER_HEADER, kvsValues = emptyList(), hasMore = false, count = 1L)
        base shouldNotBe GetResult(header = HEADER, kvsValues = listOf(KEY_VALUE), hasMore = false, count = 1L)
        base shouldNotBe GetResult(header = HEADER, kvsValues = emptyList(), hasMore = true, count = 1L)
        base shouldNotBe GetResult(header = HEADER, kvsValues = emptyList(), hasMore = false, count = 2L)
    }

    test("PutResult compares every property") {
        val base = PutResult(header = HEADER, previous = null)
        base shouldBe PutResult(header = HEADER, previous = null)
        base.hashCode() shouldBe PutResult(header = HEADER, previous = null).hashCode()
        base.toString() shouldContain "PutResult("
        base.equals("text") shouldBe false
        base shouldNotBe PutResult(header = OTHER_HEADER, previous = null)
        base shouldNotBe PutResult(header = HEADER, previous = KEY_VALUE)
    }

    test("DeleteResult compares every property") {
        val base = DeleteResult(header = HEADER, deleted = 1L, previousValues = emptyList())
        base shouldBe DeleteResult(header = HEADER, deleted = 1L, previousValues = emptyList())
        base.hashCode() shouldBe DeleteResult(header = HEADER, deleted = 1L, previousValues = emptyList()).hashCode()
        base.toString() shouldContain "DeleteResult("
        base.equals("text") shouldBe false
        base shouldNotBe DeleteResult(header = OTHER_HEADER, deleted = 1L, previousValues = emptyList())
        base shouldNotBe DeleteResult(header = HEADER, deleted = 2L, previousValues = emptyList())
        base shouldNotBe DeleteResult(header = HEADER, deleted = 1L, previousValues = listOf(KEY_VALUE))
    }

    test("WatchEvent compares every property") {
        val base = WatchEvent(type = WatchEventType.PUT, kv = KEY_VALUE, previous = null)
        base shouldBe WatchEvent(type = WatchEventType.PUT, kv = KEY_VALUE, previous = null)
        base.hashCode() shouldBe WatchEvent(type = WatchEventType.PUT, kv = KEY_VALUE, previous = null).hashCode()
        base.toString() shouldContain "WatchEvent("
        base.equals("text") shouldBe false
        base shouldNotBe WatchEvent(type = WatchEventType.DELETE, kv = KEY_VALUE, previous = null)
        base shouldNotBe WatchEvent(type = WatchEventType.PUT, kv = OTHER_KEY_VALUE, previous = null)
        base shouldNotBe WatchEvent(type = WatchEventType.PUT, kv = KEY_VALUE, previous = KEY_VALUE)
    }

    test("WatchResponse compares every property") {
        val base = WatchResponse(header = HEADER, eventsValues = emptyList())
        base shouldBe WatchResponse(header = HEADER, eventsValues = emptyList())
        base.hashCode() shouldBe WatchResponse(header = HEADER, eventsValues = emptyList()).hashCode()
        base.toString() shouldContain "WatchResponse("
        base.equals("text") shouldBe false
        base shouldNotBe WatchResponse(header = OTHER_HEADER, eventsValues = emptyList())
        base shouldNotBe WatchResponse(header = HEADER, eventsValues = listOf(EVENT))
    }

    test("LeaseGrant compares every property") {
        val base = LeaseGrant(id = 1L, ttl = 1.seconds)
        base shouldBe LeaseGrant(id = 1L, ttl = 1.seconds)
        base.hashCode() shouldBe LeaseGrant(id = 1L, ttl = 1.seconds).hashCode()
        base.toString() shouldContain "LeaseGrant("
        base.equals("text") shouldBe false
        base shouldNotBe LeaseGrant(id = 2L, ttl = 1.seconds)
        base shouldNotBe LeaseGrant(id = 1L, ttl = 2.seconds)
    }

    test("LeaseTimeToLive compares every property") {
        val base = LeaseTimeToLive(id = 1L, remaining = 1.seconds, granted = 1.seconds, keysValues = emptyList())
        base shouldBe LeaseTimeToLive(id = 1L, remaining = 1.seconds, granted = 1.seconds, keysValues = emptyList())
        base.hashCode() shouldBe LeaseTimeToLive(
            id = 1L,
            remaining = 1.seconds,
            granted = 1.seconds,
            keysValues = emptyList(),
        ).hashCode()
        base.toString() shouldContain "LeaseTimeToLive("
        base.equals("text") shouldBe false
        base shouldNotBe LeaseTimeToLive(id = 2L, remaining = 1.seconds, granted = 1.seconds, keysValues = emptyList())
        base shouldNotBe LeaseTimeToLive(id = 1L, remaining = 2.seconds, granted = 1.seconds, keysValues = emptyList())
        base shouldNotBe LeaseTimeToLive(id = 1L, remaining = 1.seconds, granted = 2.seconds, keysValues = emptyList())
        base shouldNotBe LeaseTimeToLive(
            id = 1L,
            remaining = 1.seconds,
            granted = 1.seconds,
            keysValues = listOf("k".bytes),
        )
    }

    test("Member compares every property") {
        val base = Member(
            id = 1L,
            name = "a",
            peerUrlsValues = emptyList(),
            clientUrlsValues = emptyList(),
            isLearner = false,
        )
        base shouldBe Member(
            id = 1L,
            name = "a",
            peerUrlsValues = emptyList(),
            clientUrlsValues = emptyList(),
            isLearner = false,
        )
        base.hashCode() shouldBe Member(
            id = 1L,
            name = "a",
            peerUrlsValues = emptyList(),
            clientUrlsValues = emptyList(),
            isLearner = false,
        ).hashCode()
        base.toString() shouldContain "Member("
        base.equals("text") shouldBe false
        base shouldNotBe Member(
            id = 2L,
            name = "a",
            peerUrlsValues = emptyList(),
            clientUrlsValues = emptyList(),
            isLearner = false,
        )
        base shouldNotBe Member(
            id = 1L,
            name = "b",
            peerUrlsValues = emptyList(),
            clientUrlsValues = emptyList(),
            isLearner = false,
        )
        base shouldNotBe Member(
            id = 1L,
            name = "a",
            peerUrlsValues = listOf("x"),
            clientUrlsValues = emptyList(),
            isLearner = false,
        )
        base shouldNotBe Member(
            id = 1L,
            name = "a",
            peerUrlsValues = emptyList(),
            clientUrlsValues = listOf("x"),
            isLearner = false,
        )
        base shouldNotBe Member(
            id = 1L,
            name = "a",
            peerUrlsValues = emptyList(),
            clientUrlsValues = emptyList(),
            isLearner = true,
        )
    }

    test("MemberAddResult compares every property") {
        val base = MemberAddResult(member = MEMBER, membersValues = emptyList())
        base shouldBe MemberAddResult(member = MEMBER, membersValues = emptyList())
        base.hashCode() shouldBe MemberAddResult(member = MEMBER, membersValues = emptyList()).hashCode()
        base.toString() shouldContain "MemberAddResult("
        base.equals("text") shouldBe false
        base shouldNotBe MemberAddResult(member = OTHER_MEMBER, membersValues = emptyList())
        base shouldNotBe MemberAddResult(member = MEMBER, membersValues = listOf(MEMBER))
    }

    test("Alarm compares every property") {
        val base = Alarm(memberId = 1L, type = AlarmType.NOSPACE)
        base shouldBe Alarm(memberId = 1L, type = AlarmType.NOSPACE)
        base.hashCode() shouldBe Alarm(memberId = 1L, type = AlarmType.NOSPACE).hashCode()
        base.toString() shouldContain "Alarm("
        base.equals("text") shouldBe false
        base shouldNotBe Alarm(memberId = 2L, type = AlarmType.NOSPACE)
        base shouldNotBe Alarm(memberId = 1L, type = AlarmType.CORRUPT)
    }

    test("HashKvResult compares every property") {
        val base = HashKvResult(header = HEADER, hash = 1L, compactRevision = 1L, hashRevision = 1L)
        base shouldBe HashKvResult(header = HEADER, hash = 1L, compactRevision = 1L, hashRevision = 1L)
        base.hashCode() shouldBe HashKvResult(
            header = HEADER,
            hash = 1L,
            compactRevision = 1L,
            hashRevision = 1L,
        ).hashCode()
        base.toString() shouldContain "HashKvResult("
        base.equals("text") shouldBe false
        base shouldNotBe HashKvResult(header = OTHER_HEADER, hash = 1L, compactRevision = 1L, hashRevision = 1L)
        base shouldNotBe HashKvResult(header = HEADER, hash = 2L, compactRevision = 1L, hashRevision = 1L)
        base shouldNotBe HashKvResult(header = HEADER, hash = 1L, compactRevision = 2L, hashRevision = 1L)
        base shouldNotBe HashKvResult(header = HEADER, hash = 1L, compactRevision = 1L, hashRevision = 2L)
    }

    test("ServerStatus compares every property") {
        val base = ServerStatus(
            header = HEADER,
            version = "a",
            storageVersion = "a",
            database = DATABASE,
            raft = RAFT,
            leader = 1L,
            errorsValues = emptyList(),
            isLearner = false,
        )
        base shouldBe ServerStatus(
            header = HEADER,
            version = "a",
            storageVersion = "a",
            database = DATABASE,
            raft = RAFT,
            leader = 1L,
            errorsValues = emptyList(),
            isLearner = false,
        )
        base.hashCode() shouldBe ServerStatus(
            header = HEADER,
            version = "a",
            storageVersion = "a",
            database = DATABASE,
            raft = RAFT,
            leader = 1L,
            errorsValues = emptyList(),
            isLearner = false,
        ).hashCode()
        base.toString() shouldContain "ServerStatus("
        base.equals("text") shouldBe false
        base shouldNotBe ServerStatus(
            header = OTHER_HEADER,
            version = "a",
            storageVersion = "a",
            database = DATABASE,
            raft = RAFT,
            leader = 1L,
            errorsValues = emptyList(),
            isLearner = false,
        )
        base shouldNotBe ServerStatus(
            header = HEADER,
            version = "b",
            storageVersion = "a",
            database = DATABASE,
            raft = RAFT,
            leader = 1L,
            errorsValues = emptyList(),
            isLearner = false,
        )
        base shouldNotBe ServerStatus(
            header = HEADER,
            version = "a",
            storageVersion = "b",
            database = DATABASE,
            raft = RAFT,
            leader = 1L,
            errorsValues = emptyList(),
            isLearner = false,
        )
        base shouldNotBe ServerStatus(
            header = HEADER,
            version = "a",
            storageVersion = "a",
            database = OTHER_DATABASE,
            raft = RAFT,
            leader = 1L,
            errorsValues = emptyList(),
            isLearner = false,
        )
        base shouldNotBe ServerStatus(
            header = HEADER,
            version = "a",
            storageVersion = "a",
            database = DATABASE,
            raft = OTHER_RAFT,
            leader = 1L,
            errorsValues = emptyList(),
            isLearner = false,
        )
        base shouldNotBe ServerStatus(
            header = HEADER,
            version = "a",
            storageVersion = "a",
            database = DATABASE,
            raft = RAFT,
            leader = 2L,
            errorsValues = emptyList(),
            isLearner = false,
        )
        base shouldNotBe ServerStatus(
            header = HEADER,
            version = "a",
            storageVersion = "a",
            database = DATABASE,
            raft = RAFT,
            leader = 1L,
            errorsValues = listOf("x"),
            isLearner = false,
        )
        base shouldNotBe ServerStatus(
            header = HEADER,
            version = "a",
            storageVersion = "a",
            database = DATABASE,
            raft = RAFT,
            leader = 1L,
            errorsValues = emptyList(),
            isLearner = true,
        )
    }

    test("AuthStatus compares every property") {
        val base = AuthStatus(isEnabled = false, revision = 1L)
        base shouldBe AuthStatus(isEnabled = false, revision = 1L)
        base.hashCode() shouldBe AuthStatus(isEnabled = false, revision = 1L).hashCode()
        base.toString() shouldContain "AuthStatus("
        base.equals("text") shouldBe false
        base shouldNotBe AuthStatus(isEnabled = true, revision = 1L)
        base shouldNotBe AuthStatus(isEnabled = false, revision = 2L)
    }

    test("Permission compares every property") {
        val base = Permission(type = PermissionType.READ, key = "a".bytes, rangeEnd = "a".bytes)
        base shouldBe Permission(type = PermissionType.READ, key = "a".bytes, rangeEnd = "a".bytes)
        base.hashCode() shouldBe Permission(
            type = PermissionType.READ,
            key = "a".bytes,
            rangeEnd = "a".bytes,
        ).hashCode()
        base.toString() shouldContain "Permission("
        base.equals("text") shouldBe false
        base shouldNotBe Permission(type = PermissionType.WRITE, key = "a".bytes, rangeEnd = "a".bytes)
        base shouldNotBe Permission(type = PermissionType.READ, key = "b".bytes, rangeEnd = "a".bytes)
        base shouldNotBe Permission(type = PermissionType.READ, key = "a".bytes, rangeEnd = "b".bytes)
    }

    test("DatabaseUsage compares every property") {
        val base = DatabaseUsage(size = 1L, inUse = 1L, quota = 1L)
        base shouldBe DatabaseUsage(size = 1L, inUse = 1L, quota = 1L)
        base.hashCode() shouldBe DatabaseUsage(size = 1L, inUse = 1L, quota = 1L).hashCode()
        base.toString() shouldContain "DatabaseUsage("
        base.equals("text") shouldBe false
        base shouldNotBe DatabaseUsage(size = 2L, inUse = 1L, quota = 1L)
        base shouldNotBe DatabaseUsage(size = 1L, inUse = 2L, quota = 1L)
        base shouldNotBe DatabaseUsage(size = 1L, inUse = 1L, quota = 2L)
    }

    test("RaftProgress compares every property") {
        val base = RaftProgress(index = 1L, term = 1L, appliedIndex = 1L)
        base shouldBe RaftProgress(index = 1L, term = 1L, appliedIndex = 1L)
        base.hashCode() shouldBe RaftProgress(index = 1L, term = 1L, appliedIndex = 1L).hashCode()
        base.toString() shouldContain "RaftProgress("
        base.equals("text") shouldBe false
        base shouldNotBe RaftProgress(index = 2L, term = 1L, appliedIndex = 1L)
        base shouldNotBe RaftProgress(index = 1L, term = 2L, appliedIndex = 1L)
        base shouldNotBe RaftProgress(index = 1L, term = 1L, appliedIndex = 2L)
    }

    test("TxnResult compares every property") {
        val base = TxnResult(header = HEADER, isSucceeded = false, resultsValues = emptyList())
        base shouldBe TxnResult(header = HEADER, isSucceeded = false, resultsValues = emptyList())
        base.hashCode() shouldBe TxnResult(header = HEADER, isSucceeded = false, resultsValues = emptyList()).hashCode()
        base.toString() shouldContain "TxnResult("
        base.equals("text") shouldBe false
        base shouldNotBe TxnResult(header = OTHER_HEADER, isSucceeded = false, resultsValues = emptyList())
        base shouldNotBe TxnResult(header = HEADER, isSucceeded = true, resultsValues = emptyList())
        base shouldNotBe TxnResult(header = HEADER, isSucceeded = false, resultsValues = listOf(OPERATION))
    }
})
