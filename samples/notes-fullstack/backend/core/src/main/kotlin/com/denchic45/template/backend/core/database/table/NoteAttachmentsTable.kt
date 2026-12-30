package com.denchic45.template.backend.core.database.table

import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.UuidTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.dao.UuidEntity
import org.jetbrains.exposed.v1.dao.UuidEntityClass
import org.jetbrains.exposed.v1.datetime.timestamp
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.uuid.Uuid

object NoteAttachmentsTable : UuidTable("note_attachments", "attachment_id") {
    val noteId = reference("note_id", NotesTable.id, onDelete = ReferenceOption.CASCADE)
    val userId = reference("user_id", UsersTable.id, onDelete = ReferenceOption.CASCADE)
    val attachmentType = text("attachment_type")
    val storageKey = text("storage_key").uniqueIndex()
    val originalFileName = text("original_file_name")
    val mimeType = text("mime_type")
    val sizeBytes = long("size_bytes")
    val durationMs = long("duration_ms").nullable()
    val createdAt = timestamp("created_at")

    init {
        index("idx_note_attachments_note_id", false, noteId)
        index("idx_note_attachments_user_id", false, userId)
    }
}

class NoteAttachmentEntity(id: EntityID<Uuid>) : UuidEntity(id) {
    companion object : UuidEntityClass<NoteAttachmentEntity>(NoteAttachmentsTable) {
        fun findByUser(attachmentId: Uuid, userId: Long): NoteAttachmentEntity? = transaction {
            find { (NoteAttachmentsTable.id eq attachmentId) and (NoteAttachmentsTable.userId eq userId) }
                .singleOrNull()
        }

        fun findByNoteAndUser(noteId: Uuid, userId: Long): List<NoteAttachmentEntity> = transaction {
            find { (NoteAttachmentsTable.noteId eq noteId) and (NoteAttachmentsTable.userId eq userId) }
                .orderBy(NoteAttachmentsTable.createdAt to SortOrder.ASC)
                .toList()
        }
    }

    var note by NoteEntity referencedOn NoteAttachmentsTable.noteId
    var user by UserEntity referencedOn NoteAttachmentsTable.userId
    var attachmentType by NoteAttachmentsTable.attachmentType
    var storageKey by NoteAttachmentsTable.storageKey
    var originalFileName by NoteAttachmentsTable.originalFileName
    var mimeType by NoteAttachmentsTable.mimeType
    var sizeBytes by NoteAttachmentsTable.sizeBytes
    var durationMs by NoteAttachmentsTable.durationMs
    var createdAt by NoteAttachmentsTable.createdAt
}
