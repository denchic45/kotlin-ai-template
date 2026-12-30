/*
 * @component: secure-crypto-datastore
 * @module: components:client-data
 * @targets: jvm
 * @requires: tink-java
 * @dependsOn: secure-crypto-datastore
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.crypto

import com.google.crypto.tink.Aead

class JvmCryptoManager(private val aead: Aead) : CryptoManager {
    override fun encrypt(data: ByteArray): ByteArray = aead.encrypt(data, null)
    override fun decrypt(data: ByteArray): ByteArray = aead.decrypt(data, null)
}
