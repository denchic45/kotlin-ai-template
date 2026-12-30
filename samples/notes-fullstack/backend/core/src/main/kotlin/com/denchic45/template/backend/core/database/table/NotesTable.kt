@file:OptIn(ExperimentalTime::class)

package com.denchic45.template.backend.core.database.table

import com.denchic45.template.api.note.model.NoteContext
import com.denchic45.template.api.note.model.NoteFilter
import com.denchic45.template.api.note.model.SortOrder as ApiSortOrder
import com.denchic45.template.backend.core.database.util.ilike
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.core.SortOrder as ExposedSortOrder
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.UuidTable
import org.jetbrains.exposed.v1.dao.UuidEntity
import org.jetbrains.exposed.v1.dao.UuidEntityClass
import org.jetbrains.exposed.v1.datetime.datetime
import org.jetbrains.exposed.v1.datetime.timestamp
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.time.ExperimentalTime
import kotlin.uuid.Uuid

object NotesTable : UuidTable("notes", "note_id") {
    val userId = reference("user_id", UsersTable.id, onDelete = ReferenceOption.CASCADE)
    val projectId = reference("project_id", ProjectsTable.id, onDelete = ReferenceOption.SET_NULL).nullable()

    val title = text("title")
    val content = text("content")

    val isPinned = bool("is_pinned").default(false)
    val isArchived = bool("is_archived").default(false)
    val isDeleted = bool("is_deleted").default(false)
    val reminder = datetime("reminder").nullable()
    val color = text("note_color").nullable()

    val createdAt = timestamp("created_at")
    val updatedAt = timestamp("updated_at")

    init {
        index("idx_notes_user_id_created_at", false, userId, createdAt)
        index("idx_notes_user_id_is_deleted", false, userId, isDeleted)
        index("idx_notes_user_id_reminder", false, userId, reminder)
        index("idx_notes_project_id", false, projectId)
    }
}

object NoteTagsTable : Table("note_tags") {
    val noteId = reference("note_id", NotesTable.id, onDelete = ReferenceOption.CASCADE)
    val tagId = reference("tag_id", TagsTable.id, onDelete = ReferenceOption.CASCADE)

    override val primaryKey = PrimaryKey(noteId, tagId)

    init {
        index("idx_note_tags_tag_id", false, tagId)
    }
}

class NoteEntity(id: EntityID<Uuid>) : UuidEntity(id) {
    companion object : UuidEntityClass<NoteEntity>(NotesTable) {
        fun findByUser(noteId: Uuid, userId: Long): NoteEntity? = transaction {
            find { (NotesTable.id eq noteId) and (NotesTable.userId eq userId) }.singleOrNull()
        }

        fun findFiltered(
            userId: Long,
            offset: Int,
            limit: Int,
            filter: NoteFilter
        ): List<NoteEntity> = transaction {
            var op: Op<Boolean> = NotesTable.userId eq userId

            when (val context = filter.context) {
                is NoteContext.Project -> {
                    op = op and (NotesTable.projectId eq context.id.value) and (NotesTable.isDeleted eq false) and (NotesTable.isArchived eq false)
                }
                NoteContext.Archive -> {
                    op = op and (NotesTable.isArchived eq true) and (NotesTable.isDeleted eq false)
                }
                NoteContext.Trash -> {
                    op = op and (NotesTable.isDeleted eq true)
                }
                NoteContext.Inbox -> {
                    op = op and NotesTable.projectId.isNull() and (NotesTable.isArchived eq false) and (NotesTable.isDeleted eq false)
                }
                NoteContext.All -> {
                    op = op and (NotesTable.isDeleted eq false) and (NotesTable.isArchived eq false)
                }
            }

            if (filter.searchQuery.isNotBlank()) {
                val q = "%${filter.searchQuery}%"
                op = op and ((NotesTable.title ilike q) or (NotesTable.content ilike q))
            }

            if (filter.hasReminderOnly) {
                op = op and NotesTable.reminder.isNotNull()
            }

            if (filter.selectedTagIds.isNotEmpty()) {
                val tagUuids = filter.selectedTagIds.map { it.value }
                val matchingNoteIds = NoteTagsTable
                    .select(NoteTagsTable.noteId)
                    .where { NoteTagsTable.tagId inList tagUuids }
                op = op and (NotesTable.id inSubQuery matchingNoteIds)
            }

            val sortExpression = when (filter.sortOrder) {
                ApiSortOrder.CREATED_DESC -> NotesTable.createdAt to ExposedSortOrder.DESC
                ApiSortOrder.CREATED_ASC -> NotesTable.createdAt to ExposedSortOrder.ASC
                ApiSortOrder.UPDATED_DESC -> NotesTable.updatedAt to ExposedSortOrder.DESC
                ApiSortOrder.MANUAL -> NotesTable.createdAt to ExposedSortOrder.DESC
            }

            wrapRows(
                NotesTable.selectAll()
                    .where(op)
                    .orderBy(NotesTable.isPinned to ExposedSortOrder.DESC, sortExpression)
                    .offset(offset.toLong())
                    .limit(limit)
            ).toList()
        }
    }

    var user by UserEntity referencedOn NotesTable.userId
    var project by ProjectEntity optionalReferencedOn NotesTable.projectId

    var title by NotesTable.title
    var content by NotesTable.content

    var isPinned by NotesTable.isPinned
    var isArchived by NotesTable.isArchived
    var isDeleted by NotesTable.isDeleted
    var reminder by NotesTable.reminder
    var color by NotesTable.color

    var createdAt by NotesTable.createdAt
    var updatedAt by NotesTable.updatedAt

    var tags by TagEntity via NoteTagsTable
}
