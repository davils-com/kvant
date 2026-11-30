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

package com.davils.kvant.concurrency.election

import com.davils.kvant.concurrency.Session
import com.davils.kvant.concurrency.internal.prefixOf

/**
 * Creates an election of this session under [prefix], such as `session.election("/elections/scheduler")`.
 *
 * @receiver the session whose lease holds the candidacy.
 * @param prefix the name of the election, 1 to 4096 characters; every candidate uses the same one.
 * @return the election, without a campaign yet.
 * @throws IllegalArgumentException if the prefix is empty or too long.
 * @since 1.0.0
 */
public fun Session.election(prefix: String): Election = Election(this, prefixOf(prefix))
