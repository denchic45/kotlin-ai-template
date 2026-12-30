/*
 * @component: secure-crypto-datastore
 * @module: components:client-data
 * @targets: common, android, jvm, ios
 * @requires: androidx-datastore-core, okio, kotlinx-serialization-json
 * @dependsOn: secure-crypto-datastore
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.storage

import androidx.datastore.core.okio.OkioSerializer
import com.denchic45.template.components.crypto.CryptoManager
import kotlinx.serialization.json.Json
import okio.BufferedSink
import okio.BufferedSource

class AuthSettingsSerializer(
    private val cryptoManager: CryptoManager,
    private val json: Json = Json { ignoreUnknownKeys = true }
) : OkioSerializer<AuthSettings> {
    override val defaultValue: AuthSettings = AuthSettings()

    override suspend fun readFrom(source: BufferedSource): AuthSettings {
        val bytes = source.readByteArray()
        if (bytes.isEmpty()) return defaultValue
        val decrypted = cryptoManager.decrypt(bytes)
        return try {
            json.decodeFromString<AuthSettings>(decrypted.decodeToString())
        } catch (_: Exception) {
            defaultValue
        }
    }

    override suspend fun writeTo(t: AuthSettings, sink: BufferedSink) {
        val serialized = json.encodeToString(AuthSettings.serializer(), t)
        val encrypted = cryptoManager.encrypt(serialized.encodeToByteArray())
        sink.write(encrypted)
    }
}
