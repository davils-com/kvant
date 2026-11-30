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
        description = "Test support of Kvant: an in-memory etcd with revisions, transactions, watches, leases, auth, " +
            "locks and elections, served over the in-process transport of gRPC, with fault injection and the " +
            "conformance suite that proves it against a real etcd."
    }
}

dependencies {
    api(project(":kvant-core"))
    api(libs.kore.testing)
    api(libs.krypt.authority)
    api(libs.krypt.keystore)
    api(libs.krypt.x509)
    implementation(libs.grpc.api)
    implementation(libs.grpc.netty.shaded)
    implementation(libs.grpc.core)
    implementation(libs.grpc.inprocess)
}

configurations.matching { configuration -> configuration.name == "unitTestImplementation" }.configureEach {
    dependencies.add(project.dependencies.create(libs.kotlinx.coroutines.test.get()))
}
