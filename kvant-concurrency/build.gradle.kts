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

plugins {
    id("kvant.jvm-library")
}

kreate {
    project {
        description = "Distributed coordination on etcd with Kvant: sessions, mutexes, read-write mutexes, " +
            "elections, software transactional memory, barriers, double barriers and work queues, built on the " +
            "keys, leases and watches of etcd as its own concurrency package does."
    }
}

dependencies {
    api(project(":kvant-core"))
    api(libs.knot.shutdown)
}

val testConfigurations: Set<String> = setOf("unitTestImplementation", "integrationTestImplementation")

configurations.matching { configuration -> configuration.name in testConfigurations }.configureEach {
    dependencies.add(project.dependencies.create(libs.kotlinx.coroutines.test.get()))
    dependencies.add(project.dependencies.project(mapOf("path" to ":kvant-testing")))
}

configurations.matching { configuration -> configuration.name == "integrationTestImplementation" }.configureEach {
    dependencies.add(project.dependencies.create(libs.testcontainers.get()))
}
