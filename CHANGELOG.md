# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## 1.0.0 - 2026-11-30

### Added

- **`kvant-core`, the etcd v3 client.** `etcdClient(scope) { }` configures endpoints or DNS SRV discovery with the
  synchronisation of members, TLS and mTLS through Krypt, password, token and certificate authentication, a
  namespace, timeouts, limits, retries, circuit breakers and bulkheads through Kontinuity, a minimum version of etcd
  and telemetry through Kollect and Konfetti. The client offers KV with ranges, sorting, paged listings and
  compaction, transactions with nested transactions, watches multiplexed on one stream with resumption, fragments
  and progress, leases with keepalives, cluster membership, maintenance with alarms, defragmentation, hashes,
  snapshots checked against their digest, leader moves and downgrades, and the users, roles and permissions of auth.
- **No write is sent twice.** A write that may have been applied fails with `EtcdFailure.OutcomeUnknown` instead of
  being retried; reads, watches and keepalives are retried and fail over to other members.
- **A bounded protobuf codec of its own.** gRPC runs on grpc-java with its shaded Netty, without protobuf-java and
  without protoc; every message is checked against limits of size, depth and values before it is encoded or decoded.
- **`kvant-concurrency`.** Sessions, mutexes with fencing, read-write mutexes, elections with observers, software
  transactional memory in four isolation levels, barriers, double barriers and work queues with and without
  priorities.
- **`kvant-sync`.** The mirror of a prefix, which pages a snapshot at one revision and follows it with a watch, and
  `ordered()`, which guards a store against answers that go back in time.
- **`kvant-shutdown`.** Sessions and the client in the coordinated shutdown of Knot.
- **`kvant-testing`.** An etcd in memory over the in-process transport of gRPC or over TCP and TLS, with faults, a
  test PKI and `conformanceCases()`, the behaviours of etcd that the etcd in memory shares with etcd 3.5, 3.6 and
  3.7.
- **`kvant-bom`.** One version for every Kvant module.

### Security

- **Audited before the first release.** Four independent reviews of the codec, the transport, the retries and the
  coordination recipes; every finding is fixed or documented in `SECURITY.md`.
- **Credentials reach trusted members only.** Members found through DNS SRV or the member list must lie in the SRV
  domain, in the domain of a seed or be addresses of an IP cluster, and the seeds always stay; credentials require
  host name verification.
- **Bounded answers.** `LimitSettings.maxResponseValues` bounds the values of one answer, nested messages count
  against it and a unary call refuses a second response.
- **Fencing that cannot pass by mistake.** `isHeld` of a mutex that is not held fails with
  `CoordinationFailure.NotHeld` instead of comparing against revision 0.
