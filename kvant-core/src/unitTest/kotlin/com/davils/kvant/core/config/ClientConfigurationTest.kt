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

package com.davils.kvant.core.config

import com.davils.knot.failure.failures
import com.davils.kore.core.validation.report.ValidationException
import com.davils.kore.core.validation.violation.ViolationCode
import com.davils.kore.core.version.SemanticVersion
import com.davils.kore.kheck.Logger
import com.davils.krypt.core.SecretText
import com.davils.krypt.primitive.Crypto
import com.davils.krypt.tls.TlsContext
import com.davils.krypt.tls.TlsRole
import com.davils.krypt.tls.tls
import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.etcdClient
import com.davils.kvant.core.security.Authentication
import com.davils.kvant.testing.RecordingLogger
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.CoroutineScope
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val SECURE: String = "https://etcd:2379"
private const val PLAIN: String = "http://etcd:2379"
private const val LOOKUP_DOMAIN: String = "example.com"

private val clientScope = CoroutineScope(EmptyCoroutineContext)

private fun codesOf(configure: ClientConfigurationBuilder.() -> Unit): List<ViolationCode> {
    val failure = shouldThrow<ValidationException> { etcdClient(clientScope, configure = configure).use { } }
    return failure.report.violations.map { violation -> violation.code }
}

private fun violationsOf(failure: ValidationException): List<ViolationCode> = failure.report.violations.map { it.code }

class ClientConfigurationTest : FunSpec({
    context("a configuration") {
        test("needs a discovery") {
            codesOf { } shouldContain ViolationCode.REQUIRED
        }

        test("refuses plaintext unless it is allowed and never with a credential") {
            codesOf { endpoints(PLAIN) } shouldContain ClientViolationCodes.INSECURE_TRANSPORT
            val credential = codesOf {
                endpoints(PLAIN)
                insecureTransport()
                password("user", SecretText.of("secret"))
            }
            credential shouldContain ClientViolationCodes.CREDENTIAL_OVER_PLAINTEXT
            codesOf {
                endpoints(PLAIN)
                insecureTransport()
                tls(Crypto()) { trust { isSystemIncluded = true } }
            } shouldContain ClientViolationCodes.INSECURE_TRANSPORT
            codesOf {
                endpoints(
                    "https://a:2379",
                    "http://b:2379",
                )
            } shouldContain ClientViolationCodes.INSECURE_TRANSPORT
            codesOf {
                discovery {
                    dnsSrv(
                        LOOKUP_DOMAIN,
                    ) { isSecure = false }
                }
            } shouldContain ClientViolationCodes.INSECURE_TRANSPORT
        }

        test("refuses TLS that cannot serve gRPC and certificates without an identity") {
            val crypto = Crypto()
            val context = TlsContext(tls(TlsRole.Client, crypto) { trust { isSystemIncluded = true } })
            codesOf {
                endpoints(SECURE)
                tls(context)
            } shouldContain ClientViolationCodes.INVALID_TLS
            codesOf {
                endpoints(SECURE)
                certificate()
            } shouldContain ClientViolationCodes.INVALID_TLS
        }

        test("refuses invalid endpoints, names, limits and durations without quoting them") {
            val failure = shouldThrow<ValidationException> {
                etcdClient(clientScope) {
                    name = ""
                    ioThreads = 0
                    endpoints(SECURE, "not an endpoint")
                    timeouts {
                        connect = Duration.ZERO
                        call = Duration.INFINITE
                        keepAliveTime = 10.milliseconds
                        keepAliveTimeout = (-1).seconds
                        close = Duration.ZERO
                    }
                    limits {
                        maxRequestBytes = 0
                        maxResponseBytes = 0
                        maxTransactionOperations = 0
                        maxWatchesPerStream = 0
                        watchBuffer = 0
                        maxFragmentEvents = 0
                        maxSnapshotBytes = 0L
                    }
                    version { minimum = SemanticVersion(major = 3, minor = 4, patch = 0) }
                    token(SecretText.of(""))
                }.use { }
            }
            val codes = violationsOf(failure).toSet()
            codes shouldContain ClientViolationCodes.INVALID_NAME
            codes shouldContain ClientViolationCodes.INVALID_ENDPOINT
            codes shouldContain ClientViolationCodes.INVALID_DURATION
            codes shouldContain ClientViolationCodes.INVALID_LIMIT
            codes shouldContain ClientViolationCodes.VERSION_TOO_OLD
            failure.message shouldNotContain "not an endpoint"
            codesOf {
                endpoints(SECURE)
                limits { maxRequestBytes = Int.MAX_VALUE }
            } shouldContain ClientViolationCodes.INVALID_LIMIT
        }

        test("refuses credentials without host name verification, malformed tokens and mixed lookups") {
            codesOf {
                endpoints(SECURE)
                tls(Crypto()) {
                    isHostnameVerified = false
                    trust { isSystemIncluded = true }
                }
                password("user", SecretText.of("secret"))
            } shouldContain ClientViolationCodes.INVALID_TLS
            val unchecked = ClientConfigurationBuilder()
            unchecked.endpoints(SECURE)
            unchecked.tls(Crypto()) {
                isHostnameVerified = false
                trust { isSystemIncluded = true }
            }
            val built = unchecked.build()
            built.tls?.run { context.configuration.isHostnameVerified } shouldBe false
            codesOf {
                endpoints(SECURE)
                token(SecretText.of("with space"))
            } shouldContain ClientViolationCodes.INVALID_NAME
            codesOf {
                insecureTransport()
                discovery {
                    static(SECURE)
                    dnsSrv(LOOKUP_DOMAIN) { isSecure = false }
                }
            } shouldContain ClientViolationCodes.INSECURE_TRANSPORT
            codesOf {
                endpoints(SECURE)
                limits { maxResponseValues = 0 }
            } shouldContain ClientViolationCodes.INVALID_LIMIT
            codesOf {
                discovery { dnsSrv(LOOKUP_DOMAIN) { serviceName = "a.b" } }
            } shouldContain ClientViolationCodes.INVALID_ENDPOINT
        }

        test("validates its discovery") {
            codesOf {
                discovery {
                    dnsSrv("-bad-") {
                        serviceName = "bad name"
                        refreshInterval = Duration.ZERO
                    }
                    memberSync { interval = 10.milliseconds }
                }
            } shouldContain ClientViolationCodes.INVALID_ENDPOINT
            codesOf {
                endpoints(
                    *Array(65) { index -> "https://etcd-$index:2379" },
                )
            } shouldContain ViolationCode.TOO_MANY
        }

        test("is shown without secrets") {
            val builder = ClientConfigurationBuilder()
            builder.endpoints(SECURE)
            builder.password("admin", SecretText.of("hunter2"))
            builder.namespace("/app/")
            builder.discovery { }
            val evaluated = shouldThrow<ValidationException> { builder.build() }
            evaluated.message shouldContain "more than once"
            val valid = ClientConfigurationBuilder()
            valid.discovery {
                static(SECURE)
                dnsSrv(LOOKUP_DOMAIN) {
                    serviceName = "prod"
                    refreshInterval = 1.seconds
                }
                memberSync { interval = 1.seconds }
            }
            valid.token(SecretText.of("jwt"))
            valid.tls(Crypto()) { trust { isSystemIncluded = true } }
            valid.telemetry { }
            val configuration = valid.build()
            val shown = configuration.toString()
            shown shouldNotContain "jwt"
            shown shouldContain "_etcd-client-ssl-prod._tcp.example.com"
            configuration.discovery.dnsSrv?.recordName shouldBe "_etcd-client-ssl-prod._tcp.example.com"
            Authentication.Password("u‮ser", SecretText.of("pw")).toString() shouldNotContain "‮"
            shouldThrow<IllegalStateException> { valid.name = "late" }
            configuration.timeouts.toString() shouldContain "connect"
            configuration.limits.toString() shouldContain "maxRequestBytes"
            configuration.resilience.toString() shouldContain "Resilience"
            configuration.version.toString() shouldContain "3.5.0"
            configuration.telemetry.toString() shouldContain "meters=false"
        }
    }

    context("logging and failures") {
        test("go nowhere unless they are set") {
            val defaults = ClientConfigurationBuilder()
            defaults.endpoints(SECURE)
            val configuration = defaults.build()
            configuration.logger shouldBe Logger.None
            configuration.failures shouldBe null
            configuration.toString() shouldContain "failures=false"
        }

        test("go to the logger and the failure handler that are set") {
            val logger = RecordingLogger().child("app")
            val handler = failures(clientScope)
            val builder = ClientConfigurationBuilder()
            builder.endpoints(SECURE)
            builder.logger = logger
            builder.failures = handler
            val configuration = builder.build()
            configuration.logger shouldBe logger
            configuration.failures shouldBe handler
            configuration.toString() shouldContain "logger=app"
            configuration.toString() shouldContain "failures=true"
            shouldThrow<IllegalStateException> { builder.logger = Logger.None }
            shouldThrow<IllegalStateException> { builder.failures = null }
            handler.close()
        }
    }
})
