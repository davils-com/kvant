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

import com.davils.kvant.core.EtcdClient
import com.davils.kvant.core.namespace.namespaced

/**
 * One behaviour that a real etcd shows and that the etcd in memory must show alike, checked through an [EtcdClient].
 *
 * The cases of [conformanceCases] run against the etcd in memory in the tests of Kvant and against real etcd in its
 * integration tests, which keeps the etcd in memory honest. They need no test framework: a case that fails throws an
 * [AssertionError].
 *
 * @property name what the case checks, fit to name a test.
 * @since 1.0.0
 */
public class ConformanceCase internal constructor(
    public val name: String,
    private val check: suspend CaseScope.() -> Unit,
) {
    /**
     * Checks the behaviour through [client], with every key under [prefix].
     *
     * The case writes keys, compacts the history, grants leases and adds users and roles named after [prefix]; it
     * never enables authentication.
     *
     * @param client a client of the etcd that is checked, with the rights of root while authentication is enabled.
     * @param prefix the prefix of the keys of this run, which no other run uses, such as `/conformance/7/`.
     * @throws AssertionError if the etcd behaves otherwise.
     * @since 1.0.0
     */
    public suspend fun run(client: EtcdClient, prefix: String) {
        val scope = CaseScope(client = client, space = client.namespaced(prefix), tag = tagOf(prefix))
        scope.check()
    }

    /**
     * Shows the case by its name.
     *
     * @return the case as text.
     * @since 1.0.0
     */
    override fun toString(): String = "ConformanceCase(name=$name)"

    private companion object {
        fun tagOf(prefix: String): String = "run" + prefix.filter(Char::isLetterOrDigit)
    }
}
