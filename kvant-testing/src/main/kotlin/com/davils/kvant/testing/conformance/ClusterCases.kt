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

package com.davils.kvant.testing.conformance

import com.davils.kore.core.version.SemanticVersion
import com.davils.kvant.core.cluster.Member
import kotlinx.coroutines.flow.fold

private val MINIMUM_VERSION: SemanticVersion = SemanticVersion(major = 3, minor = 5, patch = 0)
private const val DIGEST_BYTES: Long = 32L

internal val CLUSTER_CASES: List<ConformanceCase> = listOf(
    ConformanceCase("the members list themselves with their client URLs") {
        val linearizable = client.cluster.members()
        val serializable = client.cluster.members(isLinearizable = false)
        expect(isMet = linearizable.isNotEmpty(), what = "at least one member")
        expect(isMet = linearizable.all { member -> member.clientUrls.isNotEmpty() }, what = "client URLs")
        expectEqual(
            actual = serializable.map(Member::id).sorted(),
            expected = linearizable.map(Member::id).sorted(),
            what = "the members of a serializable list",
        )
    },
    ConformanceCase("the status names a leader, a supported version and a database") {
        val status = client.maintenance.status()
        expect(isMet = status.hasLeader, what = "a leader")
        expectAtLeast(actual = SemanticVersion.parse(status.version), minimum = MINIMUM_VERSION, what = "the version")
        expectAbove(actual = status.database.size, floor = 0L, what = "the size of the database")
        expect(isMet = status.errors.isEmpty(), what = "a member without errors")
        expect(isMet = client.maintenance.alarms().isEmpty(), what = "no alarm")
    },
    ConformanceCase("the hash of the keys is the same at the same revision") {
        val endpoint = client.endpoints.first()
        val revision = write("h" to "1")
        val first = client.maintenance.hashKv(endpoint, revision)
        write("h" to "2")
        val second = client.maintenance.hashKv(endpoint, revision)
        expectEqual(actual = second.hash, expected = first.hash, what = "the hash at revision $revision")
    },
    ConformanceCase("a snapshot streams the database and its digest") {
        val chunks = client.maintenance.snapshot()
        val size = patiently { chunks.fold(0L) { total, chunk -> total + chunk.size } }
        expectAbove(actual = size, floor = DIGEST_BYTES, what = "the size of the snapshot")
    },
)
