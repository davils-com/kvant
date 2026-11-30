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

package com.davils.kvant.core.internal.transport

import com.davils.krypt.tls.TlsContext
import io.grpc.netty.shaded.io.netty.handler.ssl.ApplicationProtocolConfig
import io.grpc.netty.shaded.io.netty.handler.ssl.ClientAuth
import io.grpc.netty.shaded.io.netty.handler.ssl.DelegatingSslContext
import io.grpc.netty.shaded.io.netty.handler.ssl.IdentityCipherSuiteFilter
import io.grpc.netty.shaded.io.netty.handler.ssl.JdkSslContext
import javax.net.ssl.SSLEngine

private const val H2: String = "h2"

internal class KryptSslContext private constructor(private val context: TlsContext, delegate: JdkSslContext) :
    DelegatingSslContext(delegate) {
    override fun initEngine(engine: SSLEngine) {
        val parameters = context.parameters(engine.peerHost)
        parameters.applicationProtocols = arrayOf(H2)
        engine.sslParameters = parameters
    }

    companion object {
        fun of(context: TlsContext): KryptSslContext {
            val defaults = context.parameters()
            val negotiation = ApplicationProtocolConfig(
                ApplicationProtocolConfig.Protocol.ALPN,
                ApplicationProtocolConfig.SelectorFailureBehavior.NO_ADVERTISE,
                ApplicationProtocolConfig.SelectedListenerFailureBehavior.ACCEPT,
                H2,
            )
            val delegate = JdkSslContext(
                context.sslContext,
                true,
                defaults.cipherSuites.toList(),
                IdentityCipherSuiteFilter.INSTANCE,
                negotiation,
                ClientAuth.NONE,
                defaults.protocols,
                false,
            )
            return KryptSslContext(context, delegate)
        }
    }
}
