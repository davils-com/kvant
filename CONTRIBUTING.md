# Contributing to Kvant

Thank you for helping to build Kvant. This document explains how a change gets in. The binding rules for code,
tests and the build are in [AGENTS.md](AGENTS.md); read it before your first change.

## Code of Conduct

Everyone who takes part follows the [Code of Conduct](CODE_OF_CONDUCT.md).

## How to Contribute

1. Open an issue for anything larger than a small fix, so the approach can be agreed on first. Security problems
   are never reported as an issue; see [SECURITY.md](SECURITY.md).
2. Branch from `develop` and keep the change to one concern.
3. Run `./gradlew check` and `./gradlew integrationTest` until both are green. They need JDK 25, network access
   and, for the integration tests, a running Docker.
4. Open a pull request against `develop` and describe what changed and why.

## Development Standards

### One command before you push

```bash
./gradlew check
```

It compiles with warnings as errors, runs Detekt, the tests, coverage, the API check, the license header check,
the changelog check, Trivy and the Kreate assurance gate. A pull request is only merged when it is green.

### Security first

Every answer of etcd and every input of a caller may come from an attacker. A change checks its input against the
limits first, never quotes it in a message and fails closed. A write is never sent twice: when its outcome is
unknown, the caller learns it. A change ships with tests that feed hostile input through every new sink.

### Faithful to etcd

The etcd in memory of `kvant-testing` behaves like etcd wherever the client can tell. A behaviour the client
relies on gets a case in `conformanceCases()`, which runs against the etcd in memory and against etcd 3.5, 3.6 and
3.7 in the integration tests.

### The public API is a gate

The files in the `api` folder of every module record the binary API. A deliberate change
is recorded with `./gradlew kreateApiDump`, gets an entry in [CHANGELOG.md](CHANGELOG.md) and, when it breaks
compatibility, waits for the next major version.

### Documentation

Every public declaration has KDoc with `@since`. Internal and private declarations have none, and there are no
other comments.

## Changing a Dependency

Every dependency, the classpath of `build-logic` included, is locked and verified. After changing
`gradle/libs.versions.toml`, refresh both and review what changed:

```bash
./gradlew kreateResolveAndLockAll --write-locks --write-verification-metadata pgp,sha256 --export-keys --no-configuration-cache
```

A new dependency other than a library of JetBrains or Davils needs the approval of a maintainer.

## Snapshots and Releases

`gradle.properties` holds the version in development. Every push to `develop` publishes it as a `-SNAPSHOT` to
`https://repo.davils.com/snapshots`. A release is the tag of that version without a `v`, such as `1.0.0`, pushed
on a commit of `main`; the pipeline signs it, publishes it to `https://repo.davils.com/releases` and attests it.
`kreateReleaseGuard` refuses a tag that does not equal the version, a tag on a commit outside `main` and a build with
snapshot tooling, such as a snapshot of Kreate or a Davils library. Protect the tags `[0-9]*` with a GitHub tag ruleset so that only
maintainers can push them. Before the tag, the version gets its section in [CHANGELOG.md](CHANGELOG.md).

## Commit Messages

Conventional Commits in English with the module as scope, such as `feat(core): add the mirror of a prefix` or
`fix(concurrency): fence a lost mutex`. A breaking change is marked with `!` and a `BREAKING CHANGE:`
footer.
