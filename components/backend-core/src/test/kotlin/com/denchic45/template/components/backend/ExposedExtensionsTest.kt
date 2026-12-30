package com.denchic45.template.components.backend

import com.denchic45.template.components.backend.auth.RefreshTokenEntity
import com.denchic45.template.components.backend.auth.RefreshTokensTable
import com.denchic45.template.components.backend.exposed.exists
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours

class ExposedExtensionsTest {

    @Test
    fun refreshTokensAndExistsWorkOnH2() {
        Database.connect("jdbc:h2:mem:comp_core_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL", driver = "org.h2.Driver")
        val userId = transaction {
            SchemaUtils.create(RefreshTokensTable)
            val created = RefreshTokenEntity.new {
                hash = "hash-1"
                userId = 42L
                expiresAt = Clock.System.now() + 1.hours
            }
            created.userId
        }
        transaction {
            assertTrue(RefreshTokensTable.exists { RefreshTokensTable.hash eq "hash-1" })
        }
        assertNotNull(RefreshTokenEntity.findValidByHash("hash-1"))
        assertEquals(1, RefreshTokenEntity.revokeByUserId(userId))
        assertNull(RefreshTokenEntity.findValidByHash("hash-1"))
    }
}
