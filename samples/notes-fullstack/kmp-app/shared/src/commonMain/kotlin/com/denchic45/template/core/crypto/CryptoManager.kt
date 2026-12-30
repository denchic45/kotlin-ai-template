package com.denchic45.template.core.crypto

interface CryptoManager {
    fun encrypt(data: ByteArray): ByteArray
    fun decrypt(data: ByteArray): ByteArray
}
