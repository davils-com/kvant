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

package com.davils.kvant.core.failure

import com.davils.kore.core.validation.violation.ViolationCode

/**
 * Why a call to etcd failed, as kvant tells it apart.
 *
 * Every failure says whether a write may have been applied: [Unreachable] and [Refused] guarantee that nothing was
 * sent, [Server] with [ServerError.isRefusedBeforeApply] that nothing was applied, and [OutcomeUnknown] that a write
 * was sent but its result was lost, so the caller must read before it writes again. No failure carries a key, a
 * value, a user name or any other content of a request.
 *
 * @since 1.0.0
 */
public sealed interface EtcdFailure {
    /**
     * A short, constant description of the failure that shows no content of the request.
     *
     * @since 1.0.0
     */
    public val description: String

    /**
     * etcd answered with an error.
     *
     * @property error the error etcd named, or [ServerError.UNRECOGNIZED].
     * @property code the gRPC code of the answer.
     * @since 1.0.0
     */
    public class Server(public val error: ServerError, public val code: StatusCode) : EtcdFailure {
        override val description: String get() = "etcd answered with the error ${error.name} ($code)"

        /**
         * Compares the error and the code.
         *
         * @param other the object to compare with.
         * @return `true` if [other] is the same failure.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Server && other.error == error && other.code == code

        /**
         * Combines the error and the code.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = error.hashCode() * PRIME + code.hashCode()

        /**
         * Shows the [description].
         *
         * @return the failure as text.
         * @since 1.0.0
         */
        override fun toString(): String = description
    }

    /**
     * A watch or a read asked for a revision that etcd compacted away; the caller must read the current state again.
     *
     * @property compactRevision the oldest revision etcd still keeps.
     * @since 1.0.0
     */
    public class Compacted(public val compactRevision: Long) : EtcdFailure {
        override val description: String
            get() = "the revision was compacted, etcd keeps revisions from $compactRevision"

        /**
         * Compares the compact revision.
         *
         * @param other the object to compare with.
         * @return `true` if [other] is the same failure.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Compacted && other.compactRevision == compactRevision

        /**
         * Hashes the compact revision.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = compactRevision.hashCode()

        /**
         * Shows the [description].
         *
         * @return the failure as text.
         * @since 1.0.0
         */
        override fun toString(): String = description
    }

    /**
     * A write was sent, but the connection broke or the deadline passed before its answer arrived; etcd may or may not
     * have applied it. kvant never sends such a write again on its own.
     *
     * @property code the gRPC code the call ended with.
     * @since 1.0.0
     */
    public class OutcomeUnknown(public val code: StatusCode) : EtcdFailure {
        override val description: String get() = "a write was sent but its outcome is unknown ($code)"

        /**
         * Compares the code.
         *
         * @param other the object to compare with.
         * @return `true` if [other] is the same failure.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is OutcomeUnknown && other.code == code

        /**
         * Hashes the code.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = code.hashCode()

        /**
         * Shows the [description].
         *
         * @return the failure as text.
         * @since 1.0.0
         */
        override fun toString(): String = description
    }

    /**
     * The transport failed in a way that is neither an error of etcd nor a lost write, such as a method an older etcd
     * does not offer.
     *
     * @property code the gRPC code the call ended with.
     * @since 1.0.0
     */
    public class Transport(public val code: StatusCode) : EtcdFailure {
        override val description: String get() = "the call failed in the transport ($code)"

        /**
         * Compares the code.
         *
         * @param other the object to compare with.
         * @return `true` if [other] is the same failure.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Transport && other.code == code

        /**
         * Hashes the code.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = code.hashCode()

        /**
         * Shows the [description].
         *
         * @return the failure as text.
         * @since 1.0.0
         */
        override fun toString(): String = description
    }

    /**
     * kvant refused the call before it sent it, because it breaks a limit or a rule of the client, such as a request
     * larger than the limit or a transaction with too many operations.
     *
     * @property code the code of the violated rule, such as [com.davils.kvant.core.ClientViolationCodes.REQUEST_TOO_LARGE].
     * @since 1.0.0
     */
    public class Refused(public val code: ViolationCode) : EtcdFailure {
        override val description: String get() = "the client refused the call (${code.value})"

        /**
         * Compares the code.
         *
         * @param other the object to compare with.
         * @return `true` if [other] is the same failure.
         * @since 1.0.0
         */
        override fun equals(other: Any?): Boolean = other is Refused && other.code == code

        /**
         * Hashes the code.
         *
         * @return the hash code.
         * @since 1.0.0
         */
        override fun hashCode(): Int = code.hashCode()

        /**
         * Shows the [description].
         *
         * @return the failure as text.
         * @since 1.0.0
         */
        override fun toString(): String = description
    }

    /**
     * No member could take the call within the connect timeout and the retries, so nothing was sent.
     *
     * @since 1.0.0
     */
    public data object Unreachable : EtcdFailure {
        override val description: String get() = "no member of etcd could take the call, nothing was sent"

        /**
         * Shows the [description].
         *
         * @return the failure as text.
         * @since 1.0.0
         */
        override fun toString(): String = description
    }

    /**
     * The deadline of the call passed before a read completed; nothing was changed.
     *
     * @since 1.0.0
     */
    public data object DeadlineExceeded : EtcdFailure {
        override val description: String get() = "the deadline passed before the call completed"

        /**
         * Shows the [description].
         *
         * @return the failure as text.
         * @since 1.0.0
         */
        override fun toString(): String = description
    }

    /**
     * etcd sent an answer that is not a valid message or breaks a limit of the client, such as a response larger than
     * its limit; for a write, its outcome is unknown.
     *
     * @since 1.0.0
     */
    public data object Malformed : EtcdFailure {
        override val description: String get() = "etcd sent an answer the client refused to read"

        /**
         * Shows the [description].
         *
         * @return the failure as text.
         * @since 1.0.0
         */
        override fun toString(): String = description
    }

    /**
     * The client was closed before or while the call ran.
     *
     * @since 1.0.0
     */
    public data object Closed : EtcdFailure {
        override val description: String get() = "the client is closed"

        /**
         * Shows the [description].
         *
         * @return the failure as text.
         * @since 1.0.0
         */
        override fun toString(): String = description
    }

    private companion object {
        const val PRIME: Int = 31
    }
}
