package com.denchic45.template.core.di

import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.denchic45.template.data.database.AppDatabase
import org.koin.dsl.module

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `note_attachments` (
                `id` TEXT NOT NULL,
                `note_id` TEXT NOT NULL,
                `local_path` TEXT NOT NULL,
                `mime_type` TEXT NOT NULL,
                `created_at` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_note_attachments_note_id` ON `note_attachments` (`note_id`)"
        )
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `note_attachments_new` (
                `id` TEXT NOT NULL,
                `server_id` TEXT,
                `note_id` TEXT NOT NULL,
                `type` TEXT NOT NULL,
                `file_name` TEXT NOT NULL,
                `mime_type` TEXT NOT NULL,
                `size_bytes` INTEGER NOT NULL,
                `duration_ms` INTEGER,
                `local_path` TEXT,
                `remote_url` TEXT,
                `sync_status` TEXT NOT NULL,
                `created_at` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        connection.execSQL(
            """
            INSERT INTO `note_attachments_new` (
                `id`, `server_id`, `note_id`, `type`, `file_name`, `mime_type`,
                `size_bytes`, `duration_ms`, `local_path`, `remote_url`, `sync_status`, `created_at`
            )
            SELECT
                `id`, NULL, `note_id`, 'IMAGE', `id` || '.jpg', `mime_type`,
                0, NULL, `local_path`, NULL, 'PENDING_CREATE', `created_at`
            FROM `note_attachments`
            """.trimIndent()
        )
        connection.execSQL("DROP TABLE `note_attachments`")
        connection.execSQL("ALTER TABLE `note_attachments_new` RENAME TO `note_attachments`")
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_note_attachments_note_id` ON `note_attachments` (`note_id`)"
        )
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_note_attachments_server_id` ON `note_attachments` (`server_id`)"
        )
        connection.execSQL(
            "ALTER TABLE `sync_queue` ADD COLUMN `depends_on_entity_type` TEXT"
        )
        connection.execSQL(
            "ALTER TABLE `notes` ADD COLUMN `color` TEXT"
        )
    }
}

val databaseModule = module {
    single<AppDatabase> {
        val builder = get<RoomDatabase.Builder<AppDatabase>>()
        builder.addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()
    }

    single { get<AppDatabase>().projectDao() }
    single { get<AppDatabase>().taskDao() }
    single { get<AppDatabase>().noteDao() }
    single { get<AppDatabase>().noteAttachmentDao() }
    single { get<AppDatabase>().tagDao() }
    single { get<AppDatabase>().syncQueueDao() }
}
