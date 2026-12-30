package com.denchic45.template.data.database

import androidx.room3.ColumnTypeConverters
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import com.denchic45.template.data.database.dao.NoteAttachmentDao
import com.denchic45.template.data.database.dao.NoteDao
import com.denchic45.template.data.database.dao.ProjectDao
import com.denchic45.template.data.database.dao.SyncQueueDao
import com.denchic45.template.data.database.dao.TagDao
import com.denchic45.template.data.database.dao.TaskDao
import com.denchic45.template.data.database.entity.NoteAttachmentEntity
import com.denchic45.template.data.database.entity.NoteEntity
import com.denchic45.template.data.database.entity.ProjectEntity
import com.denchic45.template.data.database.entity.SyncQueueEntity
import com.denchic45.template.data.database.entity.TagEntity
import com.denchic45.template.data.database.entity.TaskEntity

@ColumnTypeConverters(DatabaseConverters::class)
@Database(
    entities = [
        ProjectEntity::class,
        TaskEntity::class,
        NoteEntity::class,
        NoteAttachmentEntity::class,
        TagEntity::class,
        SyncQueueEntity::class
    ],
    version = 3
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun taskDao(): TaskDao
    abstract fun noteDao(): NoteDao
    abstract fun noteAttachmentDao(): NoteAttachmentDao
    abstract fun tagDao(): TagDao
    abstract fun syncQueueDao(): SyncQueueDao
}

expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
