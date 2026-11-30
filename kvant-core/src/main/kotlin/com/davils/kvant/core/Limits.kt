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

/**
 * The defaults and the bounds of every limit of kvant.
 *
 * A `DEFAULT_*` value applies unless the configuration sets another one; a `MAX_*` or `MIN_*` value is a hard bound
 * that no configuration exceeds. Raising a hard bound is a compatible change, lowering it is a breaking change.
 *
 * @since 1.0.0
 */
public object Limits {
    /**
     * The largest request unless another size is configured: 1.5 MiB, the default `--max-request-bytes` of etcd.
     *
     * @since 1.0.0
     */
    public const val DEFAULT_MAX_REQUEST_BYTES: Int = 1_572_864

    /**
     * The hard bound of the largest request: 64 MiB.
     *
     * @since 1.0.0
     */
    public const val MAX_REQUEST_BYTES: Int = 64 * 1024 * 1024

    /**
     * The largest response unless another size is configured: 16 MiB.
     *
     * @since 1.0.0
     */
    public const val DEFAULT_MAX_RESPONSE_BYTES: Int = 16 * 1024 * 1024

    /**
     * The hard bound of the largest response: 2 GiB less 9 bytes, the largest array of the JVM.
     *
     * @since 1.0.0
     */
    public const val MAX_RESPONSE_BYTES: Int = Int.MAX_VALUE - 8

    /**
     * The most operations of a transaction, counted over its nested transactions, unless another number is
     * configured: 128, the default `--max-txn-ops` of etcd.
     *
     * @since 1.0.0
     */
    public const val DEFAULT_MAX_TRANSACTION_OPERATIONS: Int = 128

    /**
     * The hard bound of the operations of a transaction: 65536.
     *
     * @since 1.0.0
     */
    public const val MAX_TRANSACTION_OPERATIONS: Int = 65_536

    /**
     * How deep transactions may nest in transactions: 8.
     *
     * @since 1.0.0
     */
    public const val MAX_TRANSACTION_DEPTH: Int = 8

    /**
     * The most endpoints of a client, given or discovered: 64.
     *
     * @since 1.0.0
     */
    public const val MAX_ENDPOINTS: Int = 64

    /**
     * The longest endpoint URL, in characters: 2048.
     *
     * @since 1.0.0
     */
    public const val MAX_ENDPOINT_LENGTH: Int = 2048

    /**
     * The most watches that share one stream unless another number is configured: 1024.
     *
     * @since 1.0.0
     */
    public const val DEFAULT_MAX_WATCHES_PER_STREAM: Int = 1024

    /**
     * The hard bound of the watches that share one stream: 65536.
     *
     * @since 1.0.0
     */
    public const val MAX_WATCHES_PER_STREAM: Int = 65_536

    /**
     * How many responses a watch buffers for a slow collector unless another number is configured: 64; when the
     * buffer is full, the stream waits.
     *
     * @since 1.0.0
     */
    public const val DEFAULT_WATCH_BUFFER: Int = 64

    /**
     * The hard bound of the responses a watch buffers: 65536.
     *
     * @since 1.0.0
     */
    public const val MAX_WATCH_BUFFER: Int = 65_536

    /**
     * The most events of one watch response assembled from fragments unless another number is configured: 1048576.
     *
     * @since 1.0.0
     */
    public const val DEFAULT_MAX_FRAGMENT_EVENTS: Int = 1_048_576

    /**
     * The hard bound of the events of one watch response assembled from fragments: 16777216.
     *
     * @since 1.0.0
     */
    public const val MAX_FRAGMENT_EVENTS: Int = 16_777_216

    /**
     * The most values one answer of etcd may hold unless another number is configured: 4194304. A nested message
     * counts four times, so that cheap input cannot grow into many objects.
     *
     * @since 1.0.0
     */
    public const val DEFAULT_MAX_RESPONSE_VALUES: Int = 4_194_304

    /**
     * The hard bound of the values of one answer: 268435456.
     *
     * @since 1.0.0
     */
    public const val MAX_RESPONSE_VALUES: Int = 268_435_456

    /**
     * The largest snapshot unless another size is configured: 16 GiB.
     *
     * @since 1.0.0
     */
    public const val DEFAULT_MAX_SNAPSHOT_BYTES: Long = 16L * 1024 * 1024 * 1024

    /**
     * The hard bound of the largest snapshot: 1 TiB.
     *
     * @since 1.0.0
     */
    public const val MAX_SNAPSHOT_BYTES: Long = 1024L * 1024 * 1024 * 1024

    /**
     * The longest token of etcd that kvant keeps, in characters: 16384.
     *
     * @since 1.0.0
     */
    public const val MAX_TOKEN_LENGTH: Int = 16_384

    /**
     * The longest name of a user or a role, in characters: 1024.
     *
     * @since 1.0.0
     */
    public const val MAX_NAME_LENGTH: Int = 1024

    /**
     * The longest name of a client in telemetry, in characters: 128.
     *
     * @since 1.0.0
     */
    public const val MAX_CLIENT_NAME_LENGTH: Int = 128

    /**
     * The longest time to live of a lease, in seconds: 9000000000, as etcd allows.
     *
     * @since 1.0.0
     */
    public const val MAX_LEASE_TTL_SECONDS: Long = 9_000_000_000L

    /**
     * The shortest interval of the keepalive pings of HTTP/2, in milliseconds: 5000; etcd closes a connection that
     * pings more often.
     *
     * @since 1.0.0
     */
    public const val MIN_KEEPALIVE_MILLIS: Long = 5_000L

    /**
     * The most threads of the event loop of one client: 64.
     *
     * @since 1.0.0
     */
    public const val MAX_IO_THREADS: Int = 64
}
