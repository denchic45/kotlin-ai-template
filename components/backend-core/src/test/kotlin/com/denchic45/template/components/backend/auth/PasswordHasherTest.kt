package com.denchic45.template.components.backend.auth

import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PasswordHasherTest {

    private val hasher = BcryptPasswordHasher(cost = 4)

    @Test
    fun hashProducesSaltedDifferentOutputsForSamePassword() {
        val h1 = hasher.hash("super-secret-123")
        val h2 = hasher.hash("super-secret-123")
        assertNotEquals(h1, h2)
        assertTrue(h1.startsWith("\$2a\$04\$"))
    }

    @Test
    fun verifyReturnsTrueForMatchingPasswordAndFalseOtherwise() {
        val hash = hasher.hash("correct-horse-battery-staple")
        assertTrue(hasher.verify("correct-horse-battery-staple", hash))
        assertFalse(hasher.verify("wrong-password", hash))
        assertFalse(hasher.verify("", hash))
    }

    @Test
    fun verifyHandlesBlankOrMalformedHashSafely() {
        assertFalse(hasher.verify("password", ""))
        assertFalse(hasher.verify("password", "   "))
        assertFalse(hasher.verify("password", "not-a-bcrypt-hash"))
    }
}
