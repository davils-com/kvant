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

package com.davils.kvant.core.internal.request

import com.davils.kvant.core.kv.SortOrder
import com.davils.kvant.core.kv.SortTarget
import kotlinx.io.bytestring.ByteString

internal class RangeSpec(
    val key: ByteString,
    val end: RangeEnd,
    val limit: Long,
    val revision: Long,
    val isSerializable: Boolean,
    val isKeysOnly: Boolean,
    val isCountOnly: Boolean,
    val sortTarget: SortTarget,
    val sortOrder: SortOrder,
    val revisions: RevisionBounds,
)
