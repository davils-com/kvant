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

package com.davils.kvant.concurrency.fixture

import com.davils.kvant.concurrency.election.Election
import com.davils.kvant.core.EtcdClient
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList

suspend fun EtcdClient.valueOf(key: String): String? {
    val result = kv.get(key.bytes)
    val found = result.kvs.singleOrNull()
    return found?.run { value.text }
}

suspend fun EtcdClient.numberOf(key: String): Int = checkNotNull(valueOf(key)).toInt()

suspend fun Election.leaders(count: Int): List<String> {
    val observed = observe()
    val leaders = observed.take(count).toList()
    return leaders.map { leader -> leader.value.text }
}
