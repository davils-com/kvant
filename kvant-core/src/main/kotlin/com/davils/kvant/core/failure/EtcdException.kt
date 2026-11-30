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
 * Thrown by every call of kvant that fails, carrying the [failure] that says why.
 *
 * The message is the description of the failure; it never shows a key, a value, a user name, a password or a token.
 * A cancelled coroutine is never turned into this exception: a [kotlinx.coroutines.CancellationException] passes as
 * it is.
 *
 * @property failure why the call failed.
 * @param cause the failure of the transport, if any; it never carries the content of a request.
 * @since 1.0.0
 */
public class EtcdException(public val failure: EtcdFailure, cause: Throwable? = null) :
    RuntimeException(failure.description, cause)
