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

package com.davils.kvant.sync

/**
 * A read answered with a revision older than one the guard of [ordered] had seen, on every attempt.
 *
 * Such answers come from a member that lags behind, which serializable reads may reach.
 *
 * @property seen the newest revision seen before the read.
 * @property answered the revision of the last answer.
 * @since 1.0.0
 */
public class OrderViolationException internal constructor(
    public val seen: Long,
    public val answered: Long,
) : RuntimeException("A read answered with revision $answered after revision $seen had been seen")
