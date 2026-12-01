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

import com.davils.kvant.core.failure.EtcdException
import com.davils.kvant.core.failure.EtcdFailure
import com.davils.kvant.core.fixture.bytes
import com.davils.kvant.core.fixture.withEtcd
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

private const val READS: Int = 6
private const val MEMBERS: Int = 3

private val key = "/hung/key".bytes
private val first = "first".bytes
private val second = "second".bytes
private val perAttempt: Duration = 300.milliseconds
private val call: Duration = 5.seconds
private val ttl: Duration = 3.seconds

class HungMemberTest : FunSpec({
    context("a member that hangs instead of failing") {
        test("costs a read no more than an attempt before it is tried again on another member") {
            withEtcd(
                options = { members = MEMBERS },
                configure = { timeouts { attempt = perAttempt } },
            ) { etcd, client ->
                client.kv.put(key = key, value = first)
                val hanging = etcd.members.first()
                hanging.freeze()
                repeat(READS) {
                    val started = TimeSource.Monotonic.markNow()
                    val read = client.kv.get(key)
                    read.kvs.single().value shouldBe first
                    (started.elapsedNow() < call / 2) shouldBe true
                }
                hanging.thaw()
            }
        }

        test("never cuts a write short, and a read gives up once every attempt of the whole call ran out") {
            withEtcd(configure = {
                timeouts {
                    attempt = perAttempt
                    this.call = 1.seconds
                }
            }) { etcd, client ->
                client.kv.get(key)
                etcd.members.single().freeze()
                val write = shouldThrow<EtcdException> { client.kv.put(key = key, value = first) }
                write.failure.shouldBeInstanceOf<EtcdFailure.OutcomeUnknown>()
                val read = shouldThrow<EtcdException> { client.kv.get(key) }
                read.failure shouldBe EtcdFailure.DeadlineExceeded
                etcd.members.single().thaw()
            }
        }

        test("loses no lease whose renewals it held, because they move to another member") {
            withEtcd(options = { members = 2 }, configure = { timeouts { attempt = perAttempt } }) { etcd, client ->
                val (holding, spare) = etcd.members
                spare.down()
                val lease = client.leases.grant(ttl)
                val renewing = launch { client.leases.keepAlive(lease.id).collect { } }
                delay(ttl / 2)
                spare.up()
                holding.freeze()
                delay(ttl * 2)
                holding.thaw()
                client.leases.timeToLive(lease.id).isExpired shouldBe false
                renewing.cancel()
            }
        }

        test("moves the watches it held to another member without missing or repeating a change") {
            withEtcd(options = { members = 2 }, configure = {
                timeouts {
                    attempt = perAttempt
                    streamProbe = perAttempt
                }
            }) { etcd, client ->
                val (holding, spare) = etcd.members
                spare.down()
                val writer = etcd.client(this, reached = listOf(spare))
                val watch = client.watcher.watch(key)
                val responses = async { watch.take(2).toList() }
                delay(perAttempt)
                client.kv.put(key = key, value = first)
                spare.up()
                delay(perAttempt)
                holding.freeze()
                writer.use { opened -> opened.kv.put(key = key, value = second) }
                val events = responses.await().flatMap { response -> response.events }
                val values = events.map { event -> event.kv.value }
                values shouldBe listOf(first, second)
                holding.thaw()
            }
        }
    }
})
