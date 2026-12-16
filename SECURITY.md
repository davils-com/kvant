# Security Policy

## Supported Versions

Security fixes are released for the latest minor version of the current major release.

| Version | Supported |
|---------|-----------|
| 2.0.x   | Yes       |
| 1.2.x   | No        |
| 1.1.x   | No        |
| 1.0.x   | No        |

## Reporting a Vulnerability

**Do not open a public issue for a security problem.**

Report it privately through GitHub's
[private vulnerability reporting](https://github.com/davils-com/kvant/security/advisories/new),
or by email to development@davils.com.

Please include:

- the affected Kvant version, module, JDK and etcd version,
- a description of the impact: what an attacker gains,
- the steps to reproduce it, ideally as a minimal Kotlin snippet or test,
- any mitigation you are already aware of.

We acknowledge a report within three working days and agree on a disclosure date with you.

## Scope

Kvant is a library: it runs with the privileges of the application that uses it. It treats as untrusted every byte
an etcd member answers and every key, value and name a caller passes on.

The following are **in scope**:

- an answer of etcd, a member or a man in the middle that makes Kvant use unbounded memory or CPU, crash with an
  unexpected exception, or accept a malformed message,
- a write that Kvant sends twice, or a write whose outcome is unknown but that Kvant reports as failed or as applied,
- a watch that skips a revision or delivers one twice,
- a password, a token or a private key that reaches a message, a `toString`, an event, a meter or a log record, or
  that is sent over plaintext,
- a key, a value or a user name that reaches a log record of Kvant,
- a snapshot that Kvant accepts although its digest does not match,
- a lock, an election or a transaction of `kvant-concurrency` that lets two holders in at once while both their
  sessions are alive.

The following are **not** vulnerabilities in Kvant:

- a vulnerability in the JDK, grpc-java, Netty, Kotlin or a Davils library; report those to the respective project,
- etcd itself, its authentication and its permissions; Kvant enforces nothing on behalf of etcd,
- `insecureTransport()`, which a caller sets on purpose,
- `kvant-testing` on a production class path; its etcd in memory and its test PKI are made for tests.

## Known Limitations

- **Risk score of the transport.** Kvant talks gRPC through grpc-java with its shaded Netty. The assurance gate of
  Kreate rates grpc-netty-shaded at a risk score of 75 and Guava, which grpc-java needs, at 40, so the gate of Kvant
  fails at 80 instead of the default. Vulnerabilities in these libraries are still found by OSV.dev and Trivy on
  every build; a vulnerability, unlike a risk score, is never accepted.
- **Logging of grpc-java.** Kvant logs only to the logger of its configuration, `Logger.None` by default, and names
  members, revisions, lease ids, methods and error names there. grpc-java logs through `java.util.logging` and its
  messages may name the address of a member; configure `java.util.logging` if that must not reach your logs.
- **Causes in log records and failure reports.** A record of an unexpected failure or of a session whose keepalive
  failed carries the failure as its cause, and the failure handler of Knot receives it as it was thrown; a failure of
  etcd keeps the gRPC status of the member as its cause, text the member chose.
- **A lock is only as safe as its session.** A holder whose lease expires, for example after a long pause of its
  process, loses the lock while it may still believe it holds it. Fence writes done under a lock with
  `isHeld(mutex)` in the transaction or with the revision of the mutex as a fencing token.
- **Serializable reads.** A serializable read may be answered by a member that lags behind; guard such reads with
  `ordered()` of `kvant-sync` when an answer must never go back in time.

- **Discovery trusts hosts by name.** DNS SRV targets must lie in the domain of the lookup, and member sync admits only
  the configured endpoints, hosts in the parent domain of a configured host or in the SRV domain, and IP addresses when
  the configured endpoints are IP addresses. Trust the members with the anchors of your cluster rather than the system
  trust store when you use discovery with credentials.
- **Text of etcd in causes.** Messages of Kvant are constant, but an `EtcdException` keeps the gRPC status of etcd as
  its cause; a log that prints causes prints text the member chose.
- **Secrets on the heap.** A password is turned into a `String` for each authentication and a token is held as one; the
  JVM cannot wipe them.
- **Decoding on the event loop.** Answers are decoded on the event loop of the client, bounded by `maxResponseBytes`
  and `maxResponseValues`; raising both far beyond their defaults raises the memory one answer may take.
- **Progress reports of old etcd.** etcd before 3.5.8 may report progress while a watch still catches up; avoid
  `requestProgress()` against such members.
- **Ordering of transactions.** `ordered()` checks reads only: a transaction may write, so it is never repeated.
- **A paused leader revokes leases.** etcd lets a leader that comes back from a pause revoke a lease that expired in
  its own view while a new leader kept it alive, and the client cannot prevent it. A session or lock on such a lease is
  lost; give leases a TTL well above the longest pause a member may suffer plus a third of the TTL.
- **A shared lease shares its locks.** A session that takes over the lease of another live session holds the same
  mutex keys as that session.

## Verifying a Release

Releases are published to `https://repo.davils.com/releases` and signed with the release key of Davils. A release
also carries a signed build provenance attestation made by the GitHub Actions run that built it:

```bash
gh attestation verify kvant-core-1.0.0.jar --repo davils-com/kvant --signer-repo davils-com/kotlin-workflow
```

Snapshots in `https://repo.davils.com/snapshots` are neither signed nor attested and are not meant for production.
