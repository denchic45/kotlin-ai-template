/*
 * @component: secure-crypto-datastore
 * @module: components:client-data
 * @targets: android
 * @requires: tink-android
 * @dependsOn: secure-crypto-datastore
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.crypto

import com.google.crypto.tink.Aead

class AndroidCryptoManager(private val aead: Aead) : CryptoManager {
    override fun encrypt(data: ByteArray): ByteArray = aead.encrypt(data, null)
    override fun decrypt(data: ByteArray): ByteArray = aead.decrypt(data, null)
}
