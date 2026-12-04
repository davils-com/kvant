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

/**
 * Lists every behaviour that a real etcd and the etcd in memory must share: reads, writes and transactions, watches,
 * the progress and history a mirror relies on, leases, the cluster, maintenance and the users and roles of auth.
 *
 * @return the cases, in the order in which they are best run.
 * @since 1.0.0
 */
public fun conformanceCases(): List<ConformanceCase> =
    KV_CASES + TXN_CASES + WATCH_CASES + MIRROR_CASES + LEASE_CASES + CLUSTER_CASES + AUTH_CASES
