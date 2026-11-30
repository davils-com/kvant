# Third-Party Material

No published artifact of Kvant contains third-party code.

The schemas in `com.davils.kvant.core.protocol.schema` are generated from the `.proto` files of etcd v3.7.4,
Copyright The etcd Authors, under the Apache License 2.0; they restate the names, numbers and types of the fields
of the etcd API, which a client needs to talk to etcd. [NOTICE](NOTICE) carries the attribution.

Kvant depends on grpc-java with its shaded Netty (Apache License 2.0) at run time, and its integration tests on
Testcontainers (MIT License). The build and the tests depend on further libraries under their own licenses;
`gradle/verification-metadata.xml` records each of them, and the Trivy license scan of `./gradlew check` checks them.
