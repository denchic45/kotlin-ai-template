package com.denchic45.template.data.model

import com.denchic45.template.api.attachment.model.AttachmentId
import com.denchic45.template.api.attachment.model.AttachmentType
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.data.sync.SyncStatus
import kotlin.time.Instant

data class NoteAttachment(
    val id: AttachmentId,
    val serverId: AttachmentId? = null,
    val noteId: NoteId?,
    val type: AttachmentType = AttachmentType.IMAGE,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long = 0L,
    val durationMs: Long? = null,
    val localPath: String? = null,
    val remoteUrl: String? = null,
    val syncStatus: SyncStatus = SyncStatus.PENDING_CREATE,
    val createdAt: Instant,
    val displayUri: String? = null,
)
