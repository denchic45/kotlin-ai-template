package com.denchic45.template.backend.attachment.mapper

import com.denchic45.template.api.attachment.model.AttachmentId
import com.denchic45.template.api.attachment.model.AttachmentResponse
import com.denchic45.template.api.attachment.model.AttachmentType
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.backend.core.database.table.NoteAttachmentEntity

data class AttachmentFileHandle(
    val storageKey: String,
    val mimeType: String,
    val originalFileName: String,
    val sizeBytes: Long,
    val type: AttachmentType,
)

fun NoteAttachmentEntity.toResponse(): AttachmentResponse = AttachmentResponse(
    id = AttachmentId(id.value),
    noteId = NoteId(note.id.value),
    type = AttachmentType.valueOf(attachmentType),
    fileName = originalFileName,
    mimeType = mimeType,
    sizeBytes = sizeBytes,
    durationMs = durationMs,
    downloadUrl = "/attachments/${id.value}/content",
    createdAt = createdAt,
)

fun NoteAttachmentEntity.toFileHandle(): AttachmentFileHandle = AttachmentFileHandle(
    storageKey = storageKey,
    mimeType = mimeType,
    originalFileName = originalFileName,
    sizeBytes = sizeBytes,
    type = AttachmentType.valueOf(attachmentType),
)
