package com.denchic45.template.components.backend.jooby

import com.denchic45.template.components.backend.jooby.auth.JoobyJwtService
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class JoobyJwtServiceTest {

    @Test
    fun generatesAndVerifiesToken() {
        val service = JoobyJwtService(jwtSecret = "test-secret-123")
        val token = service.generateToken(userId = 99L)
        val payload = service.verify(token).getOrNull()
        assertNotNull(payload)
        assertEquals(99L, payload.userId)
        assertNull(service.extractUserId("invalid-token"))
    }
}
