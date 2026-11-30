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

package com.davils.kvant.core.internal

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import com.davils.kore.core.validation.ValidationScope
import com.davils.kvant.core.ClientViolationCodes
import com.davils.kvant.core.Limits
import kotlin.reflect.KProperty
import kotlin.time.Duration

internal fun ValidationScope.checkDuration(property: KProperty<*>, value: Duration, minimum: Duration = Duration.ZERO) {
    val isValid = value.isFinite() && value.isPositive() && value >= minimum
    if (isValid) return
    fail(
        property = property,
        message = "must be finite and at least $minimum",
        code = ClientViolationCodes.INVALID_DURATION,
    )
}

internal fun ValidationScope.checkLimit(property: KProperty<*>, value: Long, bounds: LongRange) {
    if (value in bounds) return
    fail(property = property, message = "must lie in $bounds", code = ClientViolationCodes.INVALID_LIMIT)
}

internal fun ValidationScope.checkName(property: KProperty<*>, value: String, maximum: Int) {
    if (isShowableName(value, maximum)) return
    fail(
        property = property,
        message = "must hold 1 to $maximum characters that can be shown safely",
        code = ClientViolationCodes.INVALID_NAME,
    )
}

@OptIn(DavilsInternal::class)
internal fun isShowableName(value: String, maximum: Int): Boolean {
    val isSized = value.isNotEmpty() && value.length <= maximum
    return isSized && value.all { character -> !character.isSurrogate() && SafeText.isSafe(character.code) }
}

internal fun isTokenSized(length: Int): Boolean = length in 1..Limits.MAX_TOKEN_LENGTH

internal fun isTokenCharacter(character: Char): Boolean = character in TOKEN_CHARACTERS

private val TOKEN_CHARACTERS: CharRange = '!'..'~'
