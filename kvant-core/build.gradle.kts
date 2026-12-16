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
        description = "The etcd v3 client of Kvant: KV, transactions, watches, leases, cluster, maintenance and " +
            "auth over gRPC, with endpoint balancing, mTLS through Krypt, safe retries through Kontinuity and " +
            "telemetry through Kollect and Konfetti."
    }
}

dependencies {
    api(libs.kore.core)
    api(libs.kore.kheck)
    api(libs.konfetti.core)
    api(libs.kollect.core)
    api(libs.kontinuity.core)
    api(libs.kontinuity.retry)
    api(libs.kontinuity.circuit.breaker)
    api(libs.kontinuity.bulkhead)
    api(libs.krypt.core)
    api(libs.krypt.tls)
    api(libs.konnect.core)
    api(libs.konnect.internet.protocol)
    api(libs.knot.shutdown)
    api(libs.knot.failure)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.io.bytestring)
    api(libs.grpc.api)
    implementation(libs.grpc.core)
    implementation(libs.grpc.netty.shaded)
}

val testConfigurations: Set<String> = setOf("unitTestImplementation", "integrationTestImplementation")

configurations.matching { configuration -> configuration.name in testConfigurations }.configureEach {
    dependencies.add(project.dependencies.create(libs.kotlinx.coroutines.test.get()))
    dependencies.add(project.dependencies.create(libs.konfetti.testing.get()))
    dependencies.add(project.dependencies.project(mapOf("path" to ":kvant-testing")))
    dependencies.add(project.dependencies.create(libs.grpc.inprocess.get()))
}

configurations.matching { configuration -> configuration.name == "integrationTestImplementation" }.configureEach {
    dependencies.add(project.dependencies.create(libs.testcontainers.get()))
    dependencies.add(project.dependencies.create(libs.krypt.testing.get()))
}
