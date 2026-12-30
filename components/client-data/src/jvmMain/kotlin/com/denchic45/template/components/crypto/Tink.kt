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
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig

object Tink {
    fun createAead(): Aead {
        AeadConfig.register()
        val keysetHandle = KeysetHandle.generateNew(KeyTemplates.get("AES256_GCM"))
        return keysetHandle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    }
}
