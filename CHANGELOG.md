# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## 2.0.1 - 2026-12-29

### Changed

- **Kvant builds on Kore 3.5.0, konfetti 2.1.2, kollect 3.1.0, Kontinuity 3.1.0, Konnect 2.3.0, Knot 4.0.1, krypt 2.1.1,
  Kreate 5.12.2 and the pipeline of kotlin-workflow 2.2.0.** The API of Kvant is unchanged.
- The integration tests run against etcd 3.5.37, 3.6.18 and 3.7.5. The etcd in memory of kvant-testing reports 3.7.5
  unless another version is set.
- A build of main and a release no longer wait for a macOS runner. develop still tests on macOS when a runner is free.

## 2.0.0 - 2026-12-16

Kvant logs through kore-kheck and hands the unexpected failures of its background loops to a failure handler of
Knot; the binding to the shutdown of Knot moves out of the optional kvant-shutdown into kvant-core and
kvant-concurrency. Kvant moves to Kotlin 2.5.0 and the new majors of Kore, konfetti, kollect, Kontinuity, Konnect,
Knot and krypt.

### Added

- **Logging through kore-kheck.** `etcdClient(scope) { logger = ... }` takes a `com.davils.kore.kheck.Logger`,
  `Logger.None` by default. The client writes below `kvant.core.client`: the connection to a member with its version,
  a member it refuses, a change of its endpoints, a new leader, a member that answers while etcd elects one, the
  breaker of a member that opens or closes, a call that failed after its retries, a write whose outcome is unknown, a
  watch stream that is opened again, a watch whose revision was compacted, a lease it lost, an unexpected failure of
  a background loop and the steps of `shutdown()` and `close()`. Sessions and elections write below
  `kvant.concurrency.session` and `kvant.concurrency.election`, a mirror that skips a compacted history below
  `kvant.sync.mirror`. A record never carries a key, a value, a user name, a password or a token.
- **Unexpected failures go to a failure handler of Knot.** `etcdClient(scope) { failures = handler }` takes a
  `com.davils.knot.failure.FailureHandler`. A defect in the watch stream, the keepalive of leases or the discovery of
  members, a failure that is not an `EtcdException`, is submitted with the origin `etcd-watch`,
  `etcd-lease-keepalive` or `etcd-discovery` and the name of the client, logged as an error and handed to the watches
  and keepalives the loop served. Before, such a failure escaped the loop and its watches and keepalives waited
  forever.
- **`EtcdFailure.isTransient`** tells a failure that may pass when the call is made again later, such as
  `Unreachable`, `UNAVAILABLE`, `NO_LEADER`, `LEADER_CHANGED` or `TIMEOUT_DUE_TO_LEADER_FAIL`, from one that ends the
  operation, such as `PERMISSION_DENIED`, an invalid argument, a compaction or an unknown outcome.
- **`FailureClassificationBuilder.etcdFailures()`** lets a failure handler of Knot ignore the transient failures of
  etcd and those of a closed client, such as `failures(scope) { classify { etcdFailures() } }`; every other
  `EtcdException` stays recoverable and none is fatal.
- **`Namespace.configuration`**, the configuration of the client a namespace belongs to, through which
  kvant-concurrency and kvant-sync reach its logger.
- **`RecordingLogger` and `LoggedRecord` in kvant-testing**, a logger that keeps every record for tests.

### Changed

- **Breaking: kvant-shutdown is gone.** `ShutdownPlanBuilder.etcdClient(client)` moved to `com.davils.kvant.core`
  and `ShutdownPlanBuilder.session(session)` to `com.davils.kvant.concurrency`, with the same phases and task
  names. kvant-core depends on `com.davils:knot-shutdown` and `com.davils:knot-failure` as an API, kvant-concurrency
  on `com.davils:knot-shutdown`, and kvant-bom no longer names kvant-shutdown.
- **Breaking: `Namespace` declares `configuration`**, so a class of a caller that implements `Namespace` or
  `EtcdClient` implements it as well.
- **Breaking: built with Kotlin 2.5.0** at language and API version 2.5, so Kvant needs Kotlin 2.5 or newer, on
  Kore 3.4.1, konfetti 2.1.1, kollect 3.0.0, Kontinuity 3.0.0, Konnect 2.0.0, Knot 4.0.0 and krypt 2.0.0, with
  Kreate 5.12.0 and Gradle 9.9.4. An application moves to these majors together with Kvant. grpc-java 1.86.0,
  Testcontainers 2.0.5, kotlinx-coroutines 1.11.0 and kotlinx-io 0.9.3 stay.
- **TLS follows krypt 2.0.0.** A client that is given no TLS uses the defaults of krypt, which offer only the hybrid
  post-quantum key exchanges of TLS 1.3 that the JSSE provider supports; a `tls { }` of the caller decides its groups
  itself.
- **A session ends quietly on every failure of its keepalive** and logs it; before, a failure that was not an
  `EtcdException` escaped into the scope of the session.
- **The pipeline runs kotlin-workflow 2.1.1**, which removes the trust rule for local builds of Kreate before every CI
  build, and checks on Linux, Windows and macOS: the integration tests against etcd in Docker on Linux, the unit tests
  on every runner.

### Migration

| 1.x | 2.0 |
|---|---|
| `com.davils:kvant-shutdown` | `com.davils:kvant-core` and `com.davils:kvant-concurrency` |
| `import com.davils.kvant.shutdown.etcdClient` | `import com.davils.kvant.core.etcdClient` |
| `import com.davils.kvant.shutdown.session` | `import com.davils.kvant.concurrency.session` |
| a class implementing `Namespace` | implements `val configuration: ClientConfiguration` as well |

## 1.2.1 - 2026-12-05

### Fixed

- **An election no longer locks the client out of etcd.** While etcd elects a leader, every member refuses calls with
  `etcdserver: no leader`; the client counted each refusal against the circuit breaker of the member that sent it, so
  an election opened the breakers of every member at once and kept etcd out of reach for the minute the breakers stay
  open, long after the new leader was elected. Refusals that say nothing about one member (`NO_LEADER`,
  `LEADER_CHANGED` and `TIMEOUT_DUE_TO_LEADER_FAIL`) are still retried but no longer counted against its breaker.

### Changed

- **A breaker stays open for 5 seconds.** The circuit breaker of a member keeps the defaults of Kontinuity except that
  it stays open for 5 seconds instead of a minute, and `resilience { circuitBreaker { } }` starts from that default
  instead of the defaults of Kontinuity. Set `waitInOpenState` to keep a member out for longer.

## 1.2.0 - 2026-12-04

### Added

- **Warm history for mirrors.** `mirror(prefix) { historyFrom = revision }` emits every change of the prefix after
  `historyFrom` up to the revision of the snapshot as `MirrorEvent.History` before `Synced`, so a cache can serve
  consumers that resume from an older revision without reading the snapshot again. A history whose start etcd
  compacted is skipped; a compaction after the first change of it arrived fails the mirror, so the history is either
  complete or empty.
- **Progress of mirrors.** `isProgressNotified` reports `MirrorEvent.Progress(revision)` after `Synced`, a revision the
  mirror has seen every change up to; `isIsolated` gives the mirror a watch stream of its own, and
  `progressRequests` asks etcd for progress on that stream.
- **A bound on the snapshot of a mirror.** `maxKeys`, one million by default and at most one hundred million, fails a
  mirror whose snapshot holds one key more with `ClientViolationCodes.TOO_MANY_KEYS` before that key is emitted; the
  snapshot is never truncated.
- **`WatchBuilder.progressRequests`.** A flow whose every element asks etcd for a notification of progress on the
  stream of the watch, so a watch on a stream of its own can ask for progress without notifying every other stream.
- **`Faults.compact(revision)` and `Faults.delayWatch(duration)`.** The etcd in memory compacts its history without a
  call of a client and delays the messages of its watch streams in order, as a lagging member does.
- **Conformance cases for mirrors.** Progress on a stream of its own, a progress report that follows every replayed
  change and a watch that starts at the revision of a compaction.

### Changed

- **Mirrors are bounded.** A mirror whose snapshot holds more than one million keys now fails with
  `ClientViolationCodes.TOO_MANY_KEYS`; raise `maxKeys` for larger prefixes.

## 1.1.0 - 2026-12-01

### Added

- **`timeouts { attempt }`.** Every attempt of a read waits at most this long, five seconds by default and never
  longer than `call`, before it is retried on another member, so a member that hangs no longer holds a read until
  its call deadline.
- **`timeouts { streamProbe }`.** A watch stream that has been silent this long, ten seconds by default, is probed
  with a progress request; a stream whose member does not answer within `attempt` is moved to another member and
  resumes there without a gap and without a duplicate.
- **`TestMember.freeze()` and `thaw()`.** A member of the etcd in memory that behaves like a paused process: it keeps
  its connections open and answers nothing.

### Fixed

- **A hanging member no longer stalls the client.** A member that keeps its connections open but stops answering, for
  example a paused or overloaded process, is suspected for a while and asked last; reads fail over within `attempt`,
  keepalives move to another member before the lease runs out, and watches move on after their probe.
- **The version check of a member is bounded.** A member that does not answer its version check within `attempt` is
  treated as failed instead of holding every call that waits for it.
- **Closing a client after its transport ended.** Cancelling a stream whose event loop had already terminated threw
  `RejectedExecutionException`; the stream is now closed quietly.

### Security

- **A paused leader revokes leases.** `SECURITY.md` and the README now state that a leader of etcd that comes back
  from a pause revokes a lease that expired in its own view, and how long a lease must live to outlive such a pause.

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
