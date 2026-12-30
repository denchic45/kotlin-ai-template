/*
 * @component: secure-crypto-datastore
 * @module: components:client-data
 * @targets: ios
 * @requires: none
 * @dependsOn: secure-crypto-datastore
 * @docs: components/INDEX.md
 * @note: Pass-through stub — replace with iOS Keychain / CryptoKit before shipping to production.
 */
package com.denchic45.template.components.crypto

class IosCryptoManager : CryptoManager {
    override fun encrypt(data: ByteArray): ByteArray = data
    override fun decrypt(data: ByteArray): ByteArray = data
}
