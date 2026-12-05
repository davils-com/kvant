# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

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
