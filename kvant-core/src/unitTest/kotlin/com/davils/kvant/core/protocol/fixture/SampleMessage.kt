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

@file:OptIn(DavilsInternal::class)

package com.davils.kvant.core.protocol.fixture

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kvant.core.protocol.Field
import com.davils.kvant.core.protocol.FieldKind
import com.davils.kvant.core.protocol.Schema

object SampleMessage : Schema("test.Sample") {
    val SIGNED: Field = field(number = 1, name = "signed", kind = FieldKind.INT64)
    val UNSIGNED: Field = field(number = 2, name = "unsigned", kind = FieldKind.UINT64)
    val SMALL: Field = field(number = 3, name = "small", kind = FieldKind.INT32)
    val SMALL_UNSIGNED: Field = field(number = 4, name = "small_unsigned", kind = FieldKind.UINT32)
    val CHOICE: Field = field(number = 5, name = "choice", kind = FieldKind.ENUM)
    val FLAG: Field = field(number = 6, name = "flag", kind = FieldKind.BOOL)
    val DATA: Field = field(number = 7, name = "data", kind = FieldKind.BYTES)
    val TEXT: Field = field(number = 8, name = "text", kind = FieldKind.STRING)
    val CHILD: Field = field(number = 9, name = "child", kind = FieldKind.MESSAGE, target = { SampleMessage })
    val NUMBERS: Field = field(number = 10, name = "numbers", kind = FieldKind.INT64, isRepeated = true)
    val CHUNKS: Field = field(number = 11, name = "chunks", kind = FieldKind.BYTES, isRepeated = true)
    val WORDS: Field = field(number = 12, name = "words", kind = FieldKind.STRING, isRepeated = true)
    val CHILDREN: Field = field(
        number = 13,
        name = "children",
        kind = FieldKind.MESSAGE,
        isRepeated = true,
        target = { SampleMessage },
    )
    val LEFT: Field = field(number = 14, name = "left", kind = FieldKind.INT64, oneOf = "side")
    val RIGHT: Field = field(number = 15, name = "right", kind = FieldKind.BYTES, oneOf = "side")
    val NESTED_CHOICE: Field = field(
        number = 16,
        name = "nested_choice",
        kind = FieldKind.MESSAGE,
        oneOf = "side",
        target = { OtherMessage },
    )
}
