/*
 * @component: password-hasher
 * @module: components:backend-core
 * @targets: jvm
 * @requires: bcrypt
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.auth

import at.favre.lib.crypto.bcrypt.BCrypt

interface PasswordHasher {
    fun hash(password: String): String
    fun verify(password: String, hash: String): Boolean
}

/**
 * Pure-Java BCrypt [PasswordHasher] implementation (`at.favre.lib:bcrypt`).
 * Avoids native JNA binaries, so it packages cleanly in Shadow JARs and Alpine/musl containers.
 */
class BcryptPasswordHasher(
    private val cost: Int = DEFAULT_COST,
) : PasswordHasher {

    init {
        require(cost in 4..31) { "BCrypt cost must be in 4..31, got $cost" }
    }

    override fun hash(password: String): String =
        BCrypt.withDefaults().hashToString(cost, password.toCharArray())

    override fun verify(password: String, hash: String): Boolean {
        if (hash.isBlank()) return false
        return try {
            BCrypt.verifyer().verify(password.toCharArray(), hash).verified
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    companion object {
        const val DEFAULT_COST = 12
    }
}
