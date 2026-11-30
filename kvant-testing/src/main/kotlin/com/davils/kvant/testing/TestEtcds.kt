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

package com.davils.kvant.testing

/**
 * Starts an etcd in memory, such as `testEtcd { members = 3 }`; the test closes it.
 *
 * @param configure the options of the etcd.
 * @return the running etcd.
 * @throws IllegalArgumentException if an option is out of its bounds.
 * @since 1.0.0
 */
@Suppress("MissingUseCall")
public fun testEtcd(configure: TestEtcdBuilder.() -> Unit = {}): TestEtcd {
    val builder = TestEtcdBuilder()
    builder.configure()
    return builder.build()
}
