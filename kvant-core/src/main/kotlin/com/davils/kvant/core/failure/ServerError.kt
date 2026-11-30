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

/**
 * An error that etcd reports by name, as its client library knows it.
 *
 * etcd tells its errors apart by the text of the gRPC status, so [of] matches the text exactly; a status without a
 * known text is [UNRECOGNIZED].
 *
 * @property code the gRPC code etcd sends with the error.
 * @property text the exact text etcd sends.
 * @property isRefusedBeforeApply whether etcd refuses a request with this error before it applies it, so that even a
 *   write may be sent again.
 * @since 1.0.0
 */
public enum class ServerError(
    public val code: StatusCode,
    public val text: String,
    public val isRefusedBeforeApply: Boolean,
) {
    /**
     * The request names no key.
     *
     * @since 1.0.0
     */
    EMPTY_KEY(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: key is not provided",
        isRefusedBeforeApply = false,
    ),

    /**
     * A key that must exist was not found.
     *
     * @since 1.0.0
     */
    KEY_NOT_FOUND(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: key not found",
        isRefusedBeforeApply = false,
    ),

    /**
     * A put that ignores the value carries one.
     *
     * @since 1.0.0
     */
    VALUE_PROVIDED(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: value is provided",
        isRefusedBeforeApply = false,
    ),

    /**
     * A put that ignores the lease carries one.
     *
     * @since 1.0.0
     */
    LEASE_PROVIDED(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: lease is provided",
        isRefusedBeforeApply = false,
    ),

    /**
     * A transaction holds more operations than the server allows.
     *
     * @since 1.0.0
     */
    TOO_MANY_OPERATIONS(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: too many operations in txn request",
        isRefusedBeforeApply = false,
    ),

    /**
     * A transaction writes one key twice.
     *
     * @since 1.0.0
     */
    DUPLICATE_KEY(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: duplicate key given in txn request",
        isRefusedBeforeApply = false,
    ),

    /**
     * A range asks for a sort the server does not know.
     *
     * @since 1.0.0
     */
    INVALID_SORT_OPTION(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: invalid sort option",
        isRefusedBeforeApply = false,
    ),

    /**
     * The server refuses the API version the client announced.
     *
     * @since 1.0.0
     */
    INVALID_CLIENT_API_VERSION(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: invalid client api version",
        isRefusedBeforeApply = false,
    ),

    /**
     * The database reached its quota; the cluster raised the NOSPACE alarm.
     *
     * @since 1.0.0
     */
    NO_SPACE(
        code = StatusCode.RESOURCE_EXHAUSTED,
        text = "etcdserver: mvcc: database space exceeded",
        isRefusedBeforeApply = false,
    ),

    /**
     * The requested revision was compacted away.
     *
     * @since 1.0.0
     */
    COMPACTED(
        code = StatusCode.OUT_OF_RANGE,
        text = "etcdserver: mvcc: required revision has been compacted",
        isRefusedBeforeApply = false,
    ),

    /**
     * The requested revision lies in the future.
     *
     * @since 1.0.0
     */
    FUTURE_REVISION(
        code = StatusCode.OUT_OF_RANGE,
        text = "etcdserver: mvcc: required revision is a future revision",
        isRefusedBeforeApply = false,
    ),

    /**
     * The lease does not exist or expired.
     *
     * @since 1.0.0
     */
    LEASE_NOT_FOUND(
        code = StatusCode.NOT_FOUND,
        text = "etcdserver: requested lease not found",
        isRefusedBeforeApply = false,
    ),

    /**
     * A lease with the requested ID exists already.
     *
     * @since 1.0.0
     */
    LEASE_EXISTS(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: lease already exists",
        isRefusedBeforeApply = false,
    ),

    /**
     * The requested time to live is larger than the server allows.
     *
     * @since 1.0.0
     */
    LEASE_TTL_TOO_LARGE(
        code = StatusCode.OUT_OF_RANGE,
        text = "etcdserver: too large lease TTL",
        isRefusedBeforeApply = false,
    ),

    /**
     * The server cancelled a watch.
     *
     * @since 1.0.0
     */
    WATCH_CANCELED(
        code = StatusCode.CANCELLED,
        text = "etcdserver: watch is canceled by the server",
        isRefusedBeforeApply = false,
    ),

    /**
     * A member with the ID exists already.
     *
     * @since 1.0.0
     */
    MEMBER_EXISTS(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: member ID already exist",
        isRefusedBeforeApply = false,
    ),

    /**
     * Another member uses the peer URLs.
     *
     * @since 1.0.0
     */
    PEER_URL_EXISTS(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: Peer URLs already exists",
        isRefusedBeforeApply = false,
    ),

    /**
     * Too few members run to change the membership safely.
     *
     * @since 1.0.0
     */
    MEMBER_NOT_ENOUGH_STARTED(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: re-configuration failed due to not enough started members",
        isRefusedBeforeApply = false,
    ),

    /**
     * The member URLs are not valid.
     *
     * @since 1.0.0
     */
    MEMBER_BAD_URLS(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: given member URLs are invalid",
        isRefusedBeforeApply = false,
    ),

    /**
     * The member does not exist.
     *
     * @since 1.0.0
     */
    MEMBER_NOT_FOUND(
        code = StatusCode.NOT_FOUND,
        text = "etcdserver: member not found",
        isRefusedBeforeApply = false,
    ),

    /**
     * Only a learner can be promoted.
     *
     * @since 1.0.0
     */
    MEMBER_NOT_LEARNER(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: can only promote a learner member",
        isRefusedBeforeApply = false,
    ),

    /**
     * The learner is not yet in sync with the leader.
     *
     * @since 1.0.0
     */
    LEARNER_NOT_READY(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: can only promote a learner member which is in sync with leader",
        isRefusedBeforeApply = false,
    ),

    /**
     * The cluster has as many learners as it allows.
     *
     * @since 1.0.0
     */
    TOO_MANY_LEARNERS(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: too many learner members in cluster",
        isRefusedBeforeApply = false,
    ),

    /**
     * The member belongs to another cluster.
     *
     * @since 1.0.0
     */
    CLUSTER_ID_MISMATCH(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: cluster ID mismatch",
        isRefusedBeforeApply = false,
    ),

    /**
     * The request is larger than the server accepts.
     *
     * @since 1.0.0
     */
    REQUEST_TOO_LARGE(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: request is too large",
        isRefusedBeforeApply = false,
    ),

    /**
     * The server is overloaded and refused the request before it was applied.
     *
     * @since 1.0.0
     */
    TOO_MANY_REQUESTS(
        code = StatusCode.RESOURCE_EXHAUSTED,
        text = "etcdserver: too many requests",
        isRefusedBeforeApply = true,
    ),

    /**
     * Auth cannot be enabled without the user root.
     *
     * @since 1.0.0
     */
    ROOT_USER_NOT_EXIST(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: root user does not exist",
        isRefusedBeforeApply = false,
    ),

    /**
     * The user root lacks the role root.
     *
     * @since 1.0.0
     */
    ROOT_ROLE_NOT_EXIST(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: root user does not have root role",
        isRefusedBeforeApply = false,
    ),

    /**
     * The user exists already.
     *
     * @since 1.0.0
     */
    USER_ALREADY_EXISTS(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: user name already exists",
        isRefusedBeforeApply = false,
    ),

    /**
     * The user name is empty.
     *
     * @since 1.0.0
     */
    USER_EMPTY(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: user name is empty",
        isRefusedBeforeApply = false,
    ),

    /**
     * The user does not exist.
     *
     * @since 1.0.0
     */
    USER_NOT_FOUND(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: user name not found",
        isRefusedBeforeApply = false,
    ),

    /**
     * The role exists already.
     *
     * @since 1.0.0
     */
    ROLE_ALREADY_EXISTS(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: role name already exists",
        isRefusedBeforeApply = false,
    ),

    /**
     * The role does not exist.
     *
     * @since 1.0.0
     */
    ROLE_NOT_FOUND(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: role name not found",
        isRefusedBeforeApply = false,
    ),

    /**
     * The role name is empty.
     *
     * @since 1.0.0
     */
    ROLE_EMPTY(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: role name is empty",
        isRefusedBeforeApply = false,
    ),

    /**
     * The user name or the password is wrong.
     *
     * @since 1.0.0
     */
    AUTH_FAILED(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: authentication failed, invalid user ID or password",
        isRefusedBeforeApply = false,
    ),

    /**
     * A role is granted no permission.
     *
     * @since 1.0.0
     */
    PERMISSION_NOT_GIVEN(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: permission not given",
        isRefusedBeforeApply = false,
    ),

    /**
     * The user may not do this.
     *
     * @since 1.0.0
     */
    PERMISSION_DENIED(
        code = StatusCode.PERMISSION_DENIED,
        text = "etcdserver: permission denied",
        isRefusedBeforeApply = false,
    ),

    /**
     * The role is not granted to the user.
     *
     * @since 1.0.0
     */
    ROLE_NOT_GRANTED(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: role is not granted to the user",
        isRefusedBeforeApply = false,
    ),

    /**
     * The permission is not granted to the role.
     *
     * @since 1.0.0
     */
    PERMISSION_NOT_GRANTED(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: permission is not granted to the role",
        isRefusedBeforeApply = false,
    ),

    /**
     * Auth is not enabled on the cluster.
     *
     * @since 1.0.0
     */
    AUTH_NOT_ENABLED(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: authentication is not enabled",
        isRefusedBeforeApply = false,
    ),

    /**
     * The token expired or is not valid; the request was not applied.
     *
     * @since 1.0.0
     */
    INVALID_AUTH_TOKEN(
        code = StatusCode.UNAUTHENTICATED,
        text = "etcdserver: invalid auth token",
        isRefusedBeforeApply = true,
    ),

    /**
     * The auth change is not allowed.
     *
     * @since 1.0.0
     */
    INVALID_AUTH_MANAGEMENT(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: invalid auth management",
        isRefusedBeforeApply = false,
    ),

    /**
     * The token predates a change of the auth store; the request was not applied.
     *
     * @since 1.0.0
     */
    AUTH_OLD_REVISION(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: revision of auth store is old",
        isRefusedBeforeApply = true,
    ),

    /**
     * The member has no leader and refused the request before it was applied.
     *
     * @since 1.0.0
     */
    NO_LEADER(
        code = StatusCode.UNAVAILABLE,
        text = "etcdserver: no leader",
        isRefusedBeforeApply = true,
    ),

    /**
     * The member is not the leader and refused the request before it was applied.
     *
     * @since 1.0.0
     */
    NOT_LEADER(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: not leader",
        isRefusedBeforeApply = true,
    ),

    /**
     * The leader changed while the request was in flight; its outcome is unknown.
     *
     * @since 1.0.0
     */
    LEADER_CHANGED(
        code = StatusCode.UNAVAILABLE,
        text = "etcdserver: leader changed",
        isRefusedBeforeApply = false,
    ),

    /**
     * The cluster version does not support the request.
     *
     * @since 1.0.0
     */
    NOT_CAPABLE(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: not capable",
        isRefusedBeforeApply = false,
    ),

    /**
     * The member is stopping; its outcome is unknown.
     *
     * @since 1.0.0
     */
    STOPPED(
        code = StatusCode.UNAVAILABLE,
        text = "etcdserver: server stopped",
        isRefusedBeforeApply = false,
    ),

    /**
     * The request timed out inside the cluster; its outcome is unknown.
     *
     * @since 1.0.0
     */
    TIMEOUT(
        code = StatusCode.UNAVAILABLE,
        text = "etcdserver: request timed out",
        isRefusedBeforeApply = false,
    ),

    /**
     * The request timed out after a leader failure; its outcome is unknown.
     *
     * @since 1.0.0
     */
    TIMEOUT_DUE_TO_LEADER_FAIL(
        code = StatusCode.UNAVAILABLE,
        text = "etcdserver: request timed out, possibly due to previous leader failure",
        isRefusedBeforeApply = false,
    ),

    /**
     * The request timed out after a lost connection; its outcome is unknown.
     *
     * @since 1.0.0
     */
    TIMEOUT_DUE_TO_CONNECTION_LOST(
        code = StatusCode.UNAVAILABLE,
        text = "etcdserver: request timed out, possibly due to connection lost",
        isRefusedBeforeApply = false,
    ),

    /**
     * A read timed out while the member caught up; nothing was changed.
     *
     * @since 1.0.0
     */
    TIMEOUT_WAIT_APPLIED_INDEX(
        code = StatusCode.UNAVAILABLE,
        text = "etcdserver: request timed out, waiting for the applied index took too long",
        isRefusedBeforeApply = true,
    ),

    /**
     * The cluster is unhealthy and refused the request before it was applied.
     *
     * @since 1.0.0
     */
    UNHEALTHY(
        code = StatusCode.UNAVAILABLE,
        text = "etcdserver: unhealthy cluster",
        isRefusedBeforeApply = true,
    ),

    /**
     * The cluster detected a corruption.
     *
     * @since 1.0.0
     */
    CORRUPT(
        code = StatusCode.DATA_LOSS,
        text = "etcdserver: corrupt cluster",
        isRefusedBeforeApply = false,
    ),

    /**
     * A learner cannot serve the request; another member can.
     *
     * @since 1.0.0
     */
    NOT_SUPPORTED_FOR_LEARNER(
        code = StatusCode.UNAVAILABLE,
        text = "etcdserver: rpc not supported for learner",
        isRefusedBeforeApply = true,
    ),

    /**
     * The member cannot become the leader.
     *
     * @since 1.0.0
     */
    BAD_LEADER_TRANSFEREE(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: bad leader transferee",
        isRefusedBeforeApply = false,
    ),

    /**
     * The cluster version is not known yet.
     *
     * @since 1.0.0
     */
    CLUSTER_VERSION_UNAVAILABLE(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: cluster version not found during downgrade",
        isRefusedBeforeApply = false,
    ),

    /**
     * The target version of a downgrade is not a version.
     *
     * @since 1.0.0
     */
    WRONG_DOWNGRADE_VERSION_FORMAT(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: wrong downgrade target version format",
        isRefusedBeforeApply = false,
    ),

    /**
     * The cluster cannot be downgraded to the target version.
     *
     * @since 1.0.0
     */
    INVALID_DOWNGRADE_TARGET_VERSION(
        code = StatusCode.INVALID_ARGUMENT,
        text = "etcdserver: invalid downgrade target version",
        isRefusedBeforeApply = false,
    ),

    /**
     * A downgrade runs already.
     *
     * @since 1.0.0
     */
    DOWNGRADE_IN_PROCESS(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: cluster has a downgrade job in progress",
        isRefusedBeforeApply = false,
    ),

    /**
     * No downgrade runs that could be cancelled.
     *
     * @since 1.0.0
     */
    NO_INFLIGHT_DOWNGRADE(
        code = StatusCode.FAILED_PRECONDITION,
        text = "etcdserver: no inflight downgrade job",
        isRefusedBeforeApply = false,
    ),

    /**
     * The server cancelled the request.
     *
     * @since 1.0.0
     */
    CANCELED(
        code = StatusCode.CANCELLED,
        text = "etcdserver: request canceled",
        isRefusedBeforeApply = false,
    ),

    /**
     * The deadline passed inside the server.
     *
     * @since 1.0.0
     */
    DEADLINE_EXCEEDED(
        code = StatusCode.DEADLINE_EXCEEDED,
        text = "etcdserver: context deadline exceeded",
        isRefusedBeforeApply = false,
    ),

    /**
     * A status whose text kvant does not know; the request may or may not have been applied.
     *
     * @since 1.0.0
     */
    UNRECOGNIZED(
        code = StatusCode.UNKNOWN,
        text = "",
        isRefusedBeforeApply = false,
    ),
    ;

    /**
     * The errors by their text.
     *
     * @since 1.0.0
     */
    public companion object {
        private val BY_TEXT: Map<String, ServerError> = entries
            .filter { error -> error.text.isNotEmpty() }
            .associateBy(ServerError::text)

        /**
         * Finds the error with the given text.
         *
         * @param text the text of the gRPC status.
         * @return the error, or [UNRECOGNIZED] for an empty or unknown text.
         * @since 1.0.0
         */
        public fun of(text: String): ServerError = BY_TEXT[text] ?: UNRECOGNIZED
    }
}
