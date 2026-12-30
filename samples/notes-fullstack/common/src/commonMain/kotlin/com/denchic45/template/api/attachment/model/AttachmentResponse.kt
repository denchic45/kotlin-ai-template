package com.denchic45.template.api.attachment.model

import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.serializer.InstantIsoSerializer
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class AttachmentResponse(
    val id: AttachmentId,
    val noteId: NoteId,
    val type: AttachmentType,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val durationMs: Long? = null,
    val downloadUrl: String,
    @Serializable(with = InstantIsoSerializer::class)
    val createdAt: Instant,
)
