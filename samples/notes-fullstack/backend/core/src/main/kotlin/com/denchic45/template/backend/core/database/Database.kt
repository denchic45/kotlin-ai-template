package com.denchic45.template.backend.core.database

import com.denchic45.template.backend.core.database.connection.DatabaseFactory
import com.denchic45.template.backend.core.database.connection.DatabaseFactoryImpl
import com.denchic45.template.backend.core.database.connection.DatabaseFactoryTest
import com.denchic45.template.backend.core.database.table.NoteAttachmentsTable
import com.denchic45.template.backend.core.database.table.NoteTagsTable
import com.denchic45.template.backend.core.database.table.NotesTable
import com.denchic45.template.backend.core.database.table.ProjectsTable
import com.denchic45.template.backend.core.database.table.RefreshTokenEntity
import com.denchic45.template.backend.core.database.table.RefreshTokensTable
import com.denchic45.template.backend.core.database.table.TagsTable
import com.denchic45.template.backend.core.database.table.UsersTable
import org.flywaydb.core.Flyway
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.koin.dsl.module

val allTables = arrayOf(
    UsersTable,
    RefreshTokensTable,
    ProjectsTable,
    TagsTable,
    NotesTable,
    NoteAttachmentsTable,
    NoteTagsTable,
)

fun initDatabase(
    databaseFactory: DatabaseFactory,
    baselineOnMigrate: Boolean = true,
    validateOnMigrate: Boolean = true,
) {
    databaseFactory.connect()

    Flyway.configure()
        .dataSource(databaseFactory.dataSource)
        .locations("classpath:db/migration")
        .baselineOnMigrate(baselineOnMigrate)
        .validateOnMigrate(validateOnMigrate)
        .load()
        .migrate()
}

fun resetDatabase() {
    val tables = listOf(
        NoteTagsTable,
        NoteAttachmentsTable,
        NotesTable,
        TagsTable,
        ProjectsTable,
        RefreshTokensTable,
        UsersTable
    )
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

fun cleanupExpiredRefreshTokens(): Int = RefreshTokenEntity.deleteExpired()

fun databaseModule(isTest: Boolean = false) = module {
    single<DatabaseFactory> {
        if (isTest) {
            DatabaseFactoryTest()
        } else {
            DatabaseFactoryImpl(get())
        }
    }
}
