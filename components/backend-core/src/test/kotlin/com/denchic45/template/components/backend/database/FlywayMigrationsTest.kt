package com.denchic45.template.components.backend.database

import org.h2.jdbcx.JdbcDataSource
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FlywayMigrationsTest {

    @Test
    fun runMigrationsAppliesOnceAndValidatesOnRepeat() {
        val dataSource = JdbcDataSource().apply {
            setURL("jdbc:h2:mem:flyway_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL")
            user = "sa"
            password = ""
        }

        val firstRun = runMigrations(
            dataSource = dataSource,
            locations = listOf("classpath:db/test_migration"),
        )
        assertEquals(1, firstRun.migrationsExecuted)
        assertTrue(firstRun.success)

        val secondRun = runMigrations(
            dataSource = dataSource,
            locations = listOf("classpath:db/test_migration"),
        )
        assertEquals(0, secondRun.migrationsExecuted)
        assertTrue(secondRun.success)

        dataSource.connection.use { connection ->
            connection.createStatement().use { statement ->
                statement.executeUpdate("INSERT INTO sample_items (id, name) VALUES (1, 'alpha')")
                statement.executeQuery("SELECT name FROM sample_items WHERE id = 1").use { rs ->
                    assertTrue(rs.next())
                    assertEquals("alpha", rs.getString("name"))
                }
            }
        }
    }
}
