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

import java.time.Duration

plugins {
    id("kvant.base")
}

kreate {
    assurance {
        standards {
            enabled = true
            reviewEvery = Duration.ofDays(365)

            inventory {
                includes.set(setOf("*.md", "kvant-*/src/**"))
            }

            github("etcd-io/etcd") {
                note = "The etcd v3 API: the KV, Watch, Lease, Cluster, Maintenance and Auth services and their " +
                    "messages, which the codec of kvant-core encodes for etcd 3.5, 3.6 and 3.7, and the recipes of " +
                    "the concurrency package, which kvant-concurrency follows."
                tags = """^v3\.\d+\.\d+$"""
            }
            github("grpc/grpc") {
                note = "gRPC over HTTP/2: the framing, status codes and metadata kvant speaks through grpc-java."
                tags = """^v\d+\.\d+\.\d+$"""
            }
            document("Protocol Buffers encoding") {
                note = "The wire format of the bounded protobuf writer and reader behind every etcd message."
                url = "https://protobuf.dev/programming-guides/encoding/"
            }
            rfc(9113) {
                note = "HTTP/2: the transport of gRPC, negotiated with ALPN h2 over TLS."
            }
            rfc(8446) {
                note = "TLS 1.3: the only version kvant offers by default, configured through krypt-tls."
            }
            rfc(7301) {
                note = "ALPN: kvant offers h2 only."
            }
            rfc(9525) {
                note = "Service identity in TLS: the host names and IP addresses a member certificate must carry."
            }
            rfc(2782) {
                note = "DNS SRV records: the discovery of members through _etcd-client-ssl._tcp and _etcd-client._tcp."
            }
            rfc(7519) {
                note = "JSON Web Token: the opaque JWT tokens of etcd, held as secrets and never parsed by kvant."
            }
            rfc(3986) {
                note = "URIs: the endpoint URLs kvant parses strictly."
            }
            rfc(1123) {
                note = "Host names: the syntax of the endpoint hosts and SRV targets kvant accepts."
            }
            unicode {
                note = "Keys, user names and every other untrusted text are shown through SafeText of Kore."
            }
        }
    }
}
