# Security Policy

## Supported Versions

Security fixes are released for the latest minor version of the current major release.

| Version | Supported |
|---------|-----------|
| 1.0.x   | Yes       |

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
- a password, a token or a private key that reaches a message, a `toString`, an event or a meter, or that is sent
  over plaintext,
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
- **Logging of grpc-java.** Kvant never logs. grpc-java logs through `java.util.logging` and its messages may name
  the address of a member; configure `java.util.logging` if that must not reach your logs.
- **A lock is only as safe as its session.** A holder whose lease expires, for example after a long pause of its
  process, loses the lock while it may still believe it holds it. Fence writes done under a lock with
  `isHeld(mutex)` in the transaction or with the revision of the mutex as a fencing token.
- **Serializable reads.** A serializable read may be answered by a member that lags behind; guard such reads with
  `ordered()` of `kvant-sync` when an answer must never go back in time.

## Verifying a Release

Releases are published to `https://repo.davils.com/releases` and signed with the release key of Davils. A release
also carries a signed build provenance attestation made by the GitHub Actions run that built it:

```bash
gh attestation verify kvant-core-1.0.0.jar --repo davils-com/kvant --signer-repo davils-com/kotlin-workflow
```

Snapshots in `https://repo.davils.com/snapshots` are neither signed nor attested and are not meant for production.
