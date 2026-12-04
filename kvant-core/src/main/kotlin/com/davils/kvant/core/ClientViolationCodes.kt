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

package com.davils.kvant.core

import com.davils.kore.core.validation.violation.ViolationCode

/**
 * The codes of the violations that the validation of a configuration of kvant reports and of the calls it refuses
 * before sending them, next to the codes of Kore.
 *
 * The values of the codes are stable and may be stored, compared and matched by consumers.
 *
 * @since 1.0.0
 */
public object ClientViolationCodes {
    /**
     * An endpoint that is not a valid URL of etcd; its value is `kvant.invalid-endpoint`.
     *
     * @since 1.0.0
     */
    public val INVALID_ENDPOINT: ViolationCode = ViolationCode("kvant.invalid-endpoint")

    /**
     * A plaintext endpoint without the explicit permission of the configuration; its value is
     * `kvant.insecure-transport`.
     *
     * @since 1.0.0
     */
    public val INSECURE_TRANSPORT: ViolationCode = ViolationCode("kvant.insecure-transport")

    /**
     * A credential that would be sent over a plaintext connection; its value is `kvant.credential-over-plaintext`.
     *
     * @since 1.0.0
     */
    public val CREDENTIAL_OVER_PLAINTEXT: ViolationCode = ViolationCode("kvant.credential-over-plaintext")

    /**
     * A timeout or an interval that is not positive and finite or below its minimum; its value is
     * `kvant.invalid-duration`.
     *
     * @since 1.0.0
     */
    public val INVALID_DURATION: ViolationCode = ViolationCode("kvant.invalid-duration")

    /**
     * A limit outside of its bounds; its value is `kvant.invalid-limit`.
     *
     * @since 1.0.0
     */
    public val INVALID_LIMIT: ViolationCode = ViolationCode("kvant.invalid-limit")

    /**
     * A name that is empty, too long or holds characters that cannot be shown safely; its value is
     * `kvant.invalid-name`.
     *
     * @since 1.0.0
     */
    public val INVALID_NAME: ViolationCode = ViolationCode("kvant.invalid-name")

    /**
     * A request larger than the limit of the client; its value is `kvant.request-too-large`.
     *
     * @since 1.0.0
     */
    public val REQUEST_TOO_LARGE: ViolationCode = ViolationCode("kvant.request-too-large")

    /**
     * A transaction with more operations or deeper nesting than the limit of the client; its value is
     * `kvant.transaction-too-large`.
     *
     * @since 1.0.0
     */
    public val TRANSACTION_TOO_LARGE: ViolationCode = ViolationCode("kvant.transaction-too-large")

    /**
     * A request that etcd would refuse, such as an empty key or a negative limit; its value is
     * `kvant.invalid-request`.
     *
     * @since 1.0.0
     */
    public val INVALID_REQUEST: ViolationCode = ViolationCode("kvant.invalid-request")

    /**
     * A call that needs a newer etcd than the member that would serve it; its value is `kvant.not-supported`.
     *
     * @since 1.0.0
     */
    public val NOT_SUPPORTED: ViolationCode = ViolationCode("kvant.not-supported")

    /**
     * A member whose version is below the minimum of the configuration; its value is `kvant.version-too-old`.
     *
     * @since 1.0.0
     */
    public val VERSION_TOO_OLD: ViolationCode = ViolationCode("kvant.version-too-old")

    /**
     * Too many watches on one stream; its value is `kvant.too-many-watches`.
     *
     * @since 1.0.0
     */
    public val TOO_MANY_WATCHES: ViolationCode = ViolationCode("kvant.too-many-watches")

    /**
     * A TLS context that cannot serve gRPC, such as one without the application protocol `h2`, or a client
     * certificate that is required but missing; its value is `kvant.invalid-tls`.
     *
     * @since 1.0.0
     */
    public val INVALID_TLS: ViolationCode = ViolationCode("kvant.invalid-tls")

    /**
     * A call refused because the bulkhead of the client is full; its value is `kvant.too-many-calls`.
     *
     * @since 1.0.0
     */
    public val TOO_MANY_CALLS: ViolationCode = ViolationCode("kvant.too-many-calls")

    /**
     * A snapshot that holds more keys than its bound, such as the bound of a mirror; its value is
     * `kvant.too-many-keys`.
     *
     * @since 1.2.0
     */
    public val TOO_MANY_KEYS: ViolationCode = ViolationCode("kvant.too-many-keys")
}
