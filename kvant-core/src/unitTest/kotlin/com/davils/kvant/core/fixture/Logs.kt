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

package com.davils.kvant.core.fixture

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.kheck.record.LogValue
import com.davils.kvant.core.config.ClientConfigurationBuilder
import com.davils.kvant.core.protocol.ChannelOpener
import com.davils.kvant.testing.LoggedRecord
import com.davils.kvant.testing.RecordingLogger

val RecordingLogger.messages: List<String> get() = records.map(LoggedRecord::message)

fun RecordingLogger.recordOf(message: String): LoggedRecord = records.first { record -> record.message == message }

fun LoggedRecord.textOf(field: String): String? = (fields[field] as? LogValue.Text)?.value

fun LoggedRecord.numberOf(field: String): Long? = (fields[field] as? LogValue.Integer)?.value

val RecordingLogger.shown: String get() = records.joinToString { record -> "${record.message} ${record.fields}" }

fun ClientConfigurationBuilder.defective(method: String) {
    val opener = channelOpener ?: error("The test etcd sets the transport")
    channelOpener = ChannelOpener { endpoint -> DefectiveChannel(opener.open(endpoint), method) }
}
