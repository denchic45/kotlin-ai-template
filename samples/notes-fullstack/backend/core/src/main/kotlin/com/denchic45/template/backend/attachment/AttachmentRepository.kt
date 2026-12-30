package com.denchic45.template.backend.attachment

import arrow.core.Either
import arrow.core.raise.either
import com.denchic45.template.api.attachment.model.AttachmentId
import com.denchic45.template.api.attachment.model.AttachmentResponse
import com.denchic45.template.api.attachment.model.AttachmentType
import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.backend.attachment.mapper.AttachmentFileHandle
import com.denchic45.template.backend.attachment.mapper.toFileHandle
import com.denchic45.template.backend.attachment.mapper.toResponse
import com.denchic45.template.backend.core.database.table.NoteAttachmentEntity
import com.denchic45.template.backend.core.database.table.NoteEntity
import com.denchic45.template.backend.core.database.table.UserEntity
import com.denchic45.template.backend.core.database.transaction.dbTransaction
import com.denchic45.template.backend.core.storage.StoredFile
import com.denchic45.template.backend.note.get
import kotlin.time.Clock

class AttachmentRepository {

    fun requireNoteOwned(userId: Long, noteId: NoteId): Either<ApiError, Unit> = dbTransaction {
        either {
            NoteEntity.get(userId, noteId)
        }
    }

    fun findByNoteId(userId: Long, noteId: NoteId): Either<ApiError, List<AttachmentResponse>> = dbTransaction {
        either {
            NoteEntity.get(userId, noteId)
            NoteAttachmentEntity.findByNoteAndUser(noteId.value, userId).map { it.toResponse() }
        }
    }

    fun add(
        userId: Long,
        noteId: NoteId,
        stored: StoredFile,
        type: AttachmentType,
        durationMs: Long?,
    ): Either<ApiError, AttachmentResponse> = dbTransaction {
        either {
            val noteEntity = NoteEntity.get(userId, noteId)
            val userEntity = UserEntity[userId]
            val entity = NoteAttachmentEntity.new {
                note = noteEntity
                user = userEntity
                attachmentType = type.name
                storageKey = stored.key
                originalFileName = stored.originalFileName ?: stored.key.substringAfterLast('/')
                mimeType = stored.contentType
                sizeBytes = stored.sizeBytes
                this.durationMs = durationMs
                createdAt = Clock.System.now()
            }
            entity.toResponse()
        }
    }

    fun findFileForDownload(userId: Long, attachmentId: AttachmentId): Either<ApiError, AttachmentFileHandle> =
        dbTransaction {
            either {
                NoteAttachmentEntity.get(userId, attachmentId).toFileHandle()
            }
        }

    fun remove(userId: Long, attachmentId: AttachmentId): Either<ApiError, String> = dbTransaction {
        either {
            val entity = NoteAttachmentEntity.get(userId, attachmentId)
            val key = entity.storageKey
            entity.delete()
            key
        }
    }
}
