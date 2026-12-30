/*
 * @component: flyway-migrations
 * @module: components:backend-core
 * @targets: jvm
 * @requires: flyway-core, flyway-database-postgresql
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.database

import org.flywaydb.core.Flyway
import org.flywaydb.core.api.output.MigrateResult
import javax.sql.DataSource

/**
 * Runs Flyway schema migrations against [dataSource].
 * Flyway is the single source of truth for schema evolution across prod, H2 tests, and Testcontainers.
 */
fun runMigrations(
    dataSource: DataSource,
    locations: List<String> = listOf("classpath:db/migration"),
    baselineOnMigrate: Boolean = false,
    validateOnMigrate: Boolean = true,
): MigrateResult = Flyway.configure()
    .dataSource(dataSource)
    .locations(*locations.toTypedArray())
    .baselineOnMigrate(baselineOnMigrate)
    .validateOnMigrate(validateOnMigrate)
    .load()
    .migrate()
