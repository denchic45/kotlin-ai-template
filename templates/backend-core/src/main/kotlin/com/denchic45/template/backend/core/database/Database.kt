package com.denchic45.template.backend.core.database

import com.denchic45.template.backend.core.database.connection.DatabaseFactory
import com.denchic45.template.backend.core.database.connection.DatabaseFactoryImpl
import com.denchic45.template.backend.core.database.connection.DatabaseFactoryTest
import org.flywaydb.core.Flyway
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.koin.dsl.module

fun initDatabase(
    databaseFactory: DatabaseFactory,
    migrateOnStart: Boolean = true,
    locations: List<String> = listOf("classpath:db/migration"),
    baselineOnMigrate: Boolean = false,
    validateOnMigrate: Boolean = true,
) {
    databaseFactory.connect()
    if (migrateOnStart) {
        Flyway.configure()
            .dataSource(databaseFactory.dataSource)
            .locations(*locations.toTypedArray())
            .baselineOnMigrate(baselineOnMigrate)
            .validateOnMigrate(validateOnMigrate)
            .load()
            .migrate()
    }
}

fun resetDatabase(vararg tables: Table) {
    if (tables.isEmpty()) return
    transaction {
        if (db.dialect.name.equals("PostgreSQL", ignoreCase = true)) {
            val tableNames = tables.joinToString(", ") { it.tableName }
            exec("TRUNCATE TABLE $tableNames RESTART IDENTITY CASCADE")
        } else {
            exec("SET REFERENTIAL_INTEGRITY FALSE")
            tables.forEach { table ->
                exec("TRUNCATE TABLE ${table.tableName} RESTART IDENTITY")
            }
            exec("SET REFERENTIAL_INTEGRITY TRUE")
        }
    }
}

fun isDatabaseReady(
    databaseFactory: DatabaseFactory,
    timeoutSeconds: Int = 2,
): Boolean = try {
    databaseFactory.dataSource.connection.use { it.isValid(timeoutSeconds) }
} catch (_: Exception) {
    false
}

fun databaseModule(isTest: Boolean = false) = module {
    single<DatabaseFactory> {
        if (isTest) DatabaseFactoryTest() else DatabaseFactoryImpl(get())
    }
}
