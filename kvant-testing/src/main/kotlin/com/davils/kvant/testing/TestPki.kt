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

package com.davils.kvant.testing

import com.davils.kore.core.outcome.getOrNull
import com.davils.krypt.authority.CertificateAuthority
import com.davils.krypt.authority.IssuanceRequest
import com.davils.krypt.authority.profile.CertificateProfile
import com.davils.krypt.core.algorithm.KeyType
import com.davils.krypt.keystore.Identities
import com.davils.krypt.keystore.Identity
import com.davils.krypt.primitive.Crypto
import com.davils.krypt.x509.name.GeneralName
import com.davils.krypt.x509.name.distinguishedName
import com.davils.krypt.x509.path.TrustAnchor
import com.davils.kvant.testing.internal.MemoryRepository
import kotlin.time.Duration.Companion.days

private const val VALIDITY_DAYS: Int = 2
private const val ROOT: String = "kvant test root"

/**
 * A certificate authority for tests, which issues the certificates of members and clients with P-256 keys, valid for
 * two days, created by [testPki].
 *
 * It keeps its keys and certificates in memory only and must never secure anything but a test.
 *
 * @property crypto the cryptography the authority uses.
 * @since 1.0.0
 */
public class TestPki internal constructor(public val crypto: Crypto, private val authority: CertificateAuthority) {
    /**
     * The root certificate, to be trusted by the clients and the members.
     *
     * @since 1.0.0
     */
    public val anchor: TrustAnchor get() = TrustAnchor.of(authority.certificate)

    /**
     * Issues the identity of a member, valid for the given host names and IP addresses.
     *
     * @param host the first host name or IP address the member is reached at, such as `localhost`; also the common
     *   name of the certificate.
     * @param more further host names and IP addresses, such as `127.0.0.1`.
     * @return the identity with its chain.
     * @since 1.0.0
     */
    public suspend fun server(host: String, vararg more: String): Identity {
        val hosts = listOf(host) + more
        val names = hosts.map { name -> GeneralName.IpAddress.parseOrNull(name) ?: GeneralName.Dns(name) }
        return issued(CertificateProfile.TlsServer, commonName = host, names = names)
    }

    /**
     * Issues the identity of a client whose common name names the user etcd sees with `--client-cert-auth`.
     *
     * @param commonName the user name.
     * @return the identity with its chain.
     * @since 1.0.0
     */
    public suspend fun client(commonName: String): Identity =
        issued(CertificateProfile.TlsClient, commonName = commonName, names = emptyList())

    private suspend fun issued(profile: CertificateProfile, commonName: String, names: List<GeneralName>): Identity {
        val pair = crypto.keys.generate(KeyType.P256)
        val request = IssuanceRequest(
            subject = distinguishedName { commonName(commonName) },
            publicKey = pair.publicKey,
            profile = profile,
            names = names,
            validity = VALIDITY_DAYS.days,
        )
        val certificate = checkNotNull(authority.issue(request).getOrNull()) { "The test authority refused to issue" }
        val identity = Identities(crypto).of(pair.privateKey, listOf(certificate, authority.certificate))
        return checkNotNull(identity.getOrNull()) { "The issued certificate does not fit its key" }
    }

    internal companion object {
        suspend fun create(crypto: Crypto): TestPki {
            val pair = crypto.keys.generate(KeyType.P256)
            val signer = crypto.signatures.signer(pair.privateKey)
            val root = CertificateAuthority.createRoot(
                crypto = crypto,
                signer = signer,
                subject = distinguishedName { commonName(ROOT) },
                validity = (VALIDITY_DAYS * 2).days,
            )
            val authority = CertificateAuthority(
                crypto = crypto,
                certificate = root,
                signer = signer,
                repository = MemoryRepository(),
            )
            return TestPki(crypto, authority)
        }
    }
}
