package com.denchic45.template.backend.core.database

import com.denchic45.template.backend.core.database.connection.DatabaseFactory
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.testcontainers.postgresql.PostgreSQLContainer
import javax.sql.DataSource
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Integration test pattern against a real PostgreSQL instance via Testcontainers.
 * Excluded from default `./gradlew test`; run with `./gradlew integrationTest` (requires Docker).
 * Flyway is always used to initialize and validate the schema.
 */
@Tag("integration")
class PostgresMigrationIntegrationTest {

    private class TestcontainersDatabaseFactory(
        imageName: String = "postgres:17-alpine",
    ) : DatabaseFactory {
        private val container = PostgreSQLContainer(imageName)

        private val lazyDataSource = lazy {
            val config = HikariConfig().apply {
                jdbcUrl = container.jdbcUrl
                username = container.username
                password = container.password
                maximumPoolSize = 3
                isAutoCommit = false
                transactionIsolation = "TRANSACTION_REPEATABLE_READ"
            }
            config.validate()
            HikariDataSource(config)
        }

        override val dataSource: DataSource
            get() = lazyDataSource.value

        override fun connect() {
            if (!container.isRunning) {
                container.start()
            }
            Database.connect(dataSource)
        }

        override fun close() {
            if (lazyDataSource.isInitialized() && !lazyDataSource.value.isClosed) {
                lazyDataSource.value.close()
            }
            if (container.isRunning) {
                container.stop()
            }
        }
    }

    @Test
    fun migrationsAndResetWorkOnPostgres() {
        TestcontainersDatabaseFactory().use { factory ->
            initDatabase(factory)
            // Repeat to verify idempotency and Flyway validateOnMigrate.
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

            // Replace with your Exposed tables to verify zero drift against Flyway SQL on real PostgreSQL:
            // val tables = arrayOf<Table>(UsersTable, NotesTable, ...)
            val tables = emptyArray<Table>()
            if (tables.isNotEmpty()) {
                val statements = transaction {
                    SchemaUtils.statementsRequiredToActualizeScheme(*tables)
                }
                assertTrue(
                    statements.isEmpty(),
                    "Exposed schema drifted from Flyway migrations on PostgreSQL: $statements"
                )
                resetDatabase(*tables)
            }
        }
    }
}
