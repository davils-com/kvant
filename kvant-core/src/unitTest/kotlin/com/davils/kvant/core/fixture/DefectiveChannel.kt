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

package com.davils.kvant.core.fixture

import io.grpc.CallOptions
import io.grpc.ClientCall
import io.grpc.ConnectivityState
import io.grpc.ManagedChannel
import io.grpc.MethodDescriptor
import java.util.concurrent.TimeUnit

const val DEFECT: String = "A defect of the transport"

class DefectiveChannel(private val delegate: ManagedChannel, private val method: String) : ManagedChannel() {
    override fun <RequestT, ResponseT> newCall(
        methodDescriptor: MethodDescriptor<RequestT, ResponseT>,
        callOptions: CallOptions,
    ): ClientCall<RequestT, ResponseT> {
        check(methodDescriptor.fullMethodName != method) { DEFECT }
        return delegate.newCall(methodDescriptor, callOptions)
    }

    override fun authority(): String = delegate.authority()

    override fun shutdown(): ManagedChannel = delegate.shutdown()

    override fun isShutdown(): Boolean = delegate.isShutdown

    override fun isTerminated(): Boolean = delegate.isTerminated

    override fun shutdownNow(): ManagedChannel = delegate.shutdownNow()

    override fun awaitTermination(timeout: Long, unit: TimeUnit): Boolean = delegate.awaitTermination(timeout, unit)

    override fun getState(requestConnection: Boolean): ConnectivityState = delegate.getState(requestConnection)

    override fun notifyWhenStateChanged(source: ConnectivityState, callback: Runnable) {
        delegate.notifyWhenStateChanged(source, callback)
    }
}
