# AGENTS.md

Binding rules for every agent and every person working in this repository. Kvant is the etcd v3 client of Davils:
a Kotlin client for the JVM with coroutines, flows and builders, made for production and for critical systems. It is
built on Kore, the foundation library of Davils, and follows its rules; it speaks gRPC through grpc-java with its own
bounded protobuf codec, secures connections through Krypt, retries through Kontinuity, reports through Kollect and
Konfetti, logs through the logging API of Kore (kore-kheck) and hands unexpected failures to the failure handler of
Knot.
It is published under the Apache License 2.0 and is built to the standard it is used for, with security first.

## Repository

| Module | Artifact | Purpose |
|---|---|---|
| `kvant-core` | `com.davils:kvant-core` | The client: configuration, endpoints and discovery, the protobuf codec and schemas of the etcd API, KV, transactions, watches, leases, cluster, maintenance, auth, namespaces, failures, telemetry, logging and the task of the client in the shutdown of Knot |
| `kvant-concurrency` | `com.davils:kvant-concurrency` | Coordination on etcd: sessions, mutexes, read-write mutexes, elections, software transactional memory, barriers, double barriers and work queues, and the task of a session in the shutdown of Knot |
| `kvant-sync` | `com.davils:kvant-sync` | Keeping a copy of etcd: the mirror of a prefix and the ordering guard |
| `kvant-testing` | `com.davils:kvant-testing` | An etcd in memory with faults, a test PKI and the conformance suite of etcd; never on a production class path |
| `kvant-bom` | `com.davils:kvant-bom` | The bill of materials: one version for every Kvant module |
| `kvant-benchmark` | - | JMH benchmarks of the codec and of calls against the etcd in memory; never published |
| `build-logic` | - | One convention plugin per Kreate concern, composed by `kvant.jvm-library` for the modules, `kvant.bom` for the BOM, `kvant.benchmark` for the benchmarks and `kvant.root` for the root project; they hold nothing but `plugins { }` and `kreate { }` |

The root package of a module is `com.davils.kvant.<module without kvant- and without hyphens>`, such as
`com.davils.kvant.core` or `com.davils.kvant.concurrency`. Its Java module, named as `Automatic-Module-Name`, has the
same name; Kvant has no `module-info`, because grpc-java splits packages across its jars.

Validation, violations, builders and the `Davils*` annotations come from Kore (`com.davils.kore.core`); Kvant never
builds a second validation layer.

## Targets

Every module is a plain JVM library built with `kvant.jvm-library`. Code lives in `src/main/kotlin`, unit tests in
`src/unitTest/kotlin`, the tests against real etcd in `src/integrationTest/kotlin` and the benchmarks in
`src/benchmarks/kotlin`.

## Verify

```bash
./gradlew check
```

```bash
./gradlew integrationTest
```

Nothing is done until both are green. `check` compiles with warnings as errors, runs Detekt with type resolution, the
Kreate rule set and `allRules`, the unit tests, Kover verification at 97 % of lines, branches and instructions, the API
and semver check, the license header check, the changelog check, every Trivy scan, the standards check and the Kreate
assurance gate. The gate reads OSV.dev and deps.dev and Trivy downloads its database, so `check` needs the network.
`integrationTest` starts etcd 3.5, 3.6 and 3.7 in Docker through Testcontainers and needs a running Docker; the
pipeline runs it on `ubuntu-latest`. The build runs on JDK 25; `gradle/gradle-daemon-jvm.properties` pins the daemon
to it and toolchains are never downloaded.

## Code rules

Enforced by Detekt with the Kreate rule set, `allRules` and warnings as errors, without a baseline. Build scripts and
`build-logic` follow the same rules, although Detekt does not analyse them.

- **License header first.** Every `.kt`, `.kts`, `.properties` and YAML file starts with the Apache 2.0 header, byte
  for byte as in the existing files; only the files Gradle generates in `gradle/` are exempt.
- **No comments.** No `//`, no `/* */` other than the license header. Names, types and tests carry the intent.
- **KDoc on public API only**, with `@param`, `@return`, `@throws` and `@since`, and never on internal or private
  declarations. A new declaration gets the version it first ships in; existing `@since` values never change. KDoc
  states what a caller must know: behaviour on invalid input, the limits that apply, thread safety, whether a call is
  retried and every security consideration.
- **No `else`.** Return early; a `when` over a sealed type or an enum is exhaustive without `else ->`.
- **At most two chained calls.** Name intermediate results and computed conditions.
- **One top-level type per file**, named after it; a file of functions is named after its role.
- **No package for a single file.** A subpackage holds at least two files; the root package of a module and an
  `internal` package may hold one.
- **No `!!`, no `lateinit`.** Model absence as a type or return early.
- **Explicit API.** Everything is `internal` unless a consumer needs it.
- **Names.** No type, file, function or property carries the name of the library as a prefix: `EtcdClient`, never
  `KvantClient`. `Etcd` names the product the type talks to and is allowed.
- **`@DavilsInternal`** marks API shared between Davils libraries that consumers must not use, such as the protocol
  package of `kvant-core` that `kvant-testing` and the benchmarks need.
- **Immutable values.** Public types are immutable; public collections are built with `immutableList()` and the like.
- **No public `data class`.** Write a regular class with `equals`, `hashCode` and `toString`.
- **Generated code.** The schemas in `com.davils.kvant.core.protocol.schema` are generated from the `.proto` files of
  etcd, marked `@DavilsGenerated` and excluded from coverage; they are changed by regenerating them, never by hand.
- **Nothing global.** No mutable singletons and no static configuration. The only threads are those of grpc-java and
  Netty: every client owns its event loop group, named after the client and made from the thread factory of its
  configuration, and releases it when it closes.

## Security rules

Every byte etcd answers may come from a member that is broken or hostile, and every key, value and name a caller
passes may come from an attacker. Kvant fails closed.

- **A write is never sent twice.** A call that changes etcd is retried only when it provably was not sent or etcd
  refused it before applying it. When a write may have been applied, the caller gets
  `EtcdFailure.OutcomeUnknown`, never a silent retry. Reads, watches and keepalives may be retried.
- **Limits before work.** Every request is checked against `LimitSettings` before it is encoded, and every answer
  against the limits of the codec before it is decoded: the size of a message, the depth of nesting, the number of
  values, the events of a fragmented watch response and the bytes of a snapshot. Every limit has a default and a
  hard bound in `Limits`; nothing is truncated silently.
- **Strict decoding.** The codec refuses non-canonical varints, out-of-range numbers, repeated singular fields,
  invalid UTF-8 and wrong wire types; a malformed answer becomes `EtcdFailure.Malformed`.
- **No secret leaves.** Passwords and tokens live in `SecretText`, never in a `toString`, a message, an event, a
  meter or a log record. A log record carries no key, value or user name either: it names the client, endpoints,
  member ids, revisions, lease ids, methods, error names and counts.
- **No failure is swallowed.** A background loop of the client hands a failure that is not an `EtcdException` to the
  failure handler of its configuration, logs it and fails the watches and keepalives it served; it never ends
  silently and never leaves a caller waiting. A password is never sent over plaintext; plaintext is refused unless `insecureTransport()` is set.
- **Never echo input.** A message says what is wrong in constant text; keys, values and names are shown only by their
  size, and every name is escaped with `SafeText` at the sink.
- **Verify what etcd sends.** A snapshot is checked against the SHA-256 that etcd appends, a member older than the
  supported version is refused before the first call, and a watch never delivers an event twice or skips a revision.
- **Secure randomness only.** Randomness comes from `SecureEntropy`.

## etcd fidelity

The etcd in memory of `kvant-testing` must behave like etcd wherever the client can tell. Every behaviour the client
relies on is a case of `conformanceCases()`; the cases run against the etcd in memory in the unit tests of
`kvant-testing` and against etcd 3.5, 3.6 and 3.7 in the integration tests of `kvant-core`. When the client meets a
behaviour of etcd the fake lacked, the fake learns it and a conformance case or an integration test pins it. A
frozen `TestMember` stands for a paused etcd process; `HangingIntegrationTest` pins that the client survives the same
pause of a real member in each of the three versions.

## Tests

- Kotest `FunSpec` only, Kotest assertions only, no mocking library; fakes come from `kvant-testing` or a `fixture`.
- One `context` per behaviour or function; test names read as sentences.
- A fixture lives in a `fixture` folder that holds at least two files.
- Tests against the etcd in memory pin their timing to revisions, such as `startRevision`, never to delays alone.
- Every change ships with its tests; a fixed weakness ships with a test that would have caught it.

## Build

- Every module applies exactly one plugin and declares nothing but its description and its dependencies. Detekt,
  Kover, Kotest, Trivy, the compiler and publishing are configured only in `build-logic`, through Kreate.
- `build-logic` holds no Kotlin classes, no tasks of its own and no Gradle API calls beyond reading the version
  catalog and, as in krypt, the substitution of `org.lz4:lz4-java` by `at.yawk.lz4:lz4-java` on the classpaths of
  Detekt, which Kreate cannot express.
- Dependencies are declared in `gradle/libs.versions.toml`. Libraries of JetBrains and of Davils (Kore, Konfetti,
  Kollect, Kontinuity, Krypt, Konnect, Knot) may be added when they are needed; every other dependency needs the
  approval of a maintainer. Approved are grpc-java (`grpc-api`, `grpc-core`, `grpc-netty-shaded`, and
  `grpc-inprocess` for the etcd in memory) and Testcontainers for the integration tests. Kvant uses no protobuf-java
  and no protoc. Resilience comes from Kontinuity as a direct dependency, never from a module of its own. Knot is an API
  dependency: `knot-shutdown` of kvant-core and kvant-concurrency, `knot-failure` of kvant-core. Logging comes from
  `kore-kheck`, the logging API of Kore, never from an implementation such as kheck.
- grpc-java resolves the endpoints of a client through its DNS resolver, with targets of the form `dns:///host:port`,
  because grpc-netty does not resolve unresolved socket addresses. grpc-java logs through `java.util.logging`; Kvant
  logs only to the `logger` of its configuration.
- Only `repo.davils.com` serves `com.davils` and its subgroups, through `exclusiveContent`. Everything else comes
  from Maven Central, except the Gradle plugins that only the Gradle Plugin Portal has. Nothing is ever resolved from
  `mavenLocal()`.
- After a dependency changes, refresh the locks and the verification metadata and review what changed:

  ```bash
  ./gradlew kreateResolveAndLockAll --write-locks --write-verification-metadata pgp,sha256 --export-keys --no-configuration-cache
  ```

- Kvant is released only with released versions of Kreate and the Davils libraries; `gradle/verification-metadata.xml`
  trusts `com.davils` artifacts only by the signature of the Davils release key and by the one trust rule of Kreate
  local development for `-local-SNAPSHOT` builds, which `kreateLocalPublish` installs on a developer's machine and
  which the pipeline removes before every build.
- The assurance gate of Kvant fails at a risk score of 80 instead of the default, because grpc-netty-shaded scores 75
  and Guava, which grpc-java needs, 40: a transport for etcd without them would mean a second gRPC implementation.
  This is decided for Kvant alone and recorded in `kvant.assurance`. A finding that is a known, harmless property of a
  dependency gets an `ignore` rule there, with a reason, the exact module and an expiry date no more than six months
  ahead. CRITICAL and HIGH findings can never be ignored.

## Public API

The `api/*.api` dumps are the contract. `kreateApiCheck` fails on every unrecorded change and `kreateApiSemverCheck`
on a version that does not match it. A deliberate change is recorded with `./gradlew kreateApiDump` and gets a
`CHANGELOG.md` entry. A breaking change needs a major version and a commit marked as breaking.

## Releases

The version lives in `gradle.properties` and nowhere else. Every build without a release tag is a `-SNAPSHOT`. A
release is a tag without a `v`, such as `1.0.0`, that equals that version and sits on a commit of `main`. Snapshots go
to `https://repo.davils.com/snapshots`, releases to `https://repo.davils.com/releases`, and never to Maven Central.

## Git

Work on `develop`, release from `main`. Conventional Commits in English with the module as scope, such as
`feat(core): ...`, `fix(testing): ...` or `test(concurrency): ...`. Small commits, one concern each. Commit only when
asked. No `Co-Authored-By` trailer and no other attribution to tools or AI assistants.
