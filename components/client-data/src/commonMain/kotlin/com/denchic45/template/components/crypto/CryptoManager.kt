/*
 * @component: secure-crypto-datastore
 * @module: components:client-data
 * @targets: common, android, jvm, ios
 * @requires: androidx-datastore-core, okio, tink-android, tink-java
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.crypto

interface CryptoManager {
    fun encrypt(data: ByteArray): ByteArray
    fun decrypt(data: ByteArray): ByteArray
}
