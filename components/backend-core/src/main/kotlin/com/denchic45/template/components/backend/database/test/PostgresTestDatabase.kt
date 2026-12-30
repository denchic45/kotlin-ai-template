/*
 * @component: postgres-test-database
 * @module: components:backend-core
 * @targets: jvm
 * @requires: flyway-core, flyway-database-postgresql, hikaricp, postgresql, testcontainers, testcontainers-postgresql, testcontainers-junit-jupiter
 * @dependsOn: flyway-migrations
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.database.test

import com.denchic45.template.components.backend.database.runMigrations
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.api.output.MigrateResult
import org.jetbrains.exposed.v1.jdbc.Database
import org.testcontainers.postgresql.PostgreSQLContainer
import javax.sql.DataSource

/**
 * Testcontainers-backed PostgreSQL database helper for integration tests (`@Tag("integration")`).
 * Always initializes the schema through Flyway via [runMigrations].
 */
class PostgresTestDatabase(
    imageName: String = DEFAULT_IMAGE,
) : AutoCloseable {

    companion object {
        const val DEFAULT_IMAGE = "postgres:17-alpine"
    }

    val container: PostgreSQLContainer = PostgreSQLContainer(imageName)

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

    val dataSource: DataSource
        get() = lazyDataSource.value

    fun startAndConnect(
        locations: List<String> = listOf("classpath:db/migration"),
        baselineOnMigrate: Boolean = false,
        validateOnMigrate: Boolean = true,
    ): MigrateResult {
        if (!container.isRunning) {
            container.start()
        }
        Database.connect(dataSource)
        return runMigrations(
            dataSource = dataSource,
            locations = locations,
            baselineOnMigrate = baselineOnMigrate,
            validateOnMigrate = validateOnMigrate,
        )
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
