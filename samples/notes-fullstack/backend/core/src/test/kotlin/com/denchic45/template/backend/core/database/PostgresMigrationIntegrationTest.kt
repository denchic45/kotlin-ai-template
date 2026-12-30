package com.denchic45.template.backend.core.database

import com.denchic45.template.backend.core.database.connection.DatabaseFactory
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.testcontainers.postgresql.PostgreSQLContainer
import javax.sql.DataSource
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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
            initDatabase(factory, baselineOnMigrate = false)
            // Repeat to verify idempotency and Flyway validateOnMigrate.
            initDatabase(factory, baselineOnMigrate = false)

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

            val driftStatements = transaction {
                SchemaUtils.statementsRequiredToActualizeScheme(*allTables)
            }
            assertTrue(
                driftStatements.isEmpty(),
                "Exposed schema drifted from Flyway V1__init.sql on PostgreSQL: $driftStatements"
            )

            resetDatabase()
        }
    }
}
