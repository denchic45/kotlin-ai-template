package com.denchic45.template.backend.core.database

import com.denchic45.template.backend.core.database.connection.DatabaseFactoryTest
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Fast H2 (`MODE=PostgreSQL`) migration test pattern.
 * Runs as part of default `./gradlew test` without Docker.
 * Flyway is always used as the single source of truth for schema management.
 */
class SchemaMigrationTest {

    @Test
    fun migrationsApplyIdempotentlyOnH2() {
        DatabaseFactoryTest(dbName = "schema_migration_test").use { factory ->
            // First run applies db/migration/V1__init.sql via Flyway.
            initDatabase(factory)
            // Second run verifies idempotency and Flyway validation.
            initDatabase(factory)

            val appliedVersions = factory.dataSource.connection.use { connection ->
                connection.createStatement().use { statement ->
                    statement.executeQuery(
                        """SELECT "version" FROM "flyway_schema_history" WHERE "success" = TRUE ORDER BY "installed_rank""""
                    ).use { rs ->
                        buildList {
                            while (rs.next()) {
                                rs.getString("version")?.let(::add)
                            }
                        }
                    }
                }
            }
            assertEquals(listOf("1"), appliedVersions)

            // Replace with your Exposed tables to assert zero schema drift against Flyway SQL:
            // val tables = arrayOf<Table>(UsersTable, NotesTable, ...)
            val tables = emptyArray<Table>()
            if (tables.isNotEmpty()) {
                val statements = transaction {
                    SchemaUtils.statementsRequiredToActualizeScheme(*tables)
                }
                assertTrue(
                    statements.isEmpty(),
                    "Exposed schema drifted from Flyway migrations: $statements"
                )
            }
        }
    }
}
