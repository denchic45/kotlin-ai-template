package com.denchic45.template.data.database.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.denchic45.template.api.attachment.model.AttachmentId
import com.denchic45.template.api.attachment.model.AttachmentType
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.data.sync.SyncStatus
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
@Entity(
    tableName = "note_attachments",
    indices = [
        Index(value = ["note_id"]),
        Index(value = ["server_id"], unique = true)
    ]
)
data class NoteAttachmentEntity(
    @PrimaryKey
    val id: AttachmentId,
    @ColumnInfo(name = "server_id")
    val serverId: AttachmentId? = null,
    @ColumnInfo(name = "note_id")
    val noteId: NoteId,
    val type: AttachmentType = AttachmentType.IMAGE,
    @ColumnInfo(name = "file_name")
    val fileName: String,
    @ColumnInfo(name = "mime_type")
    val mimeType: String,
    @ColumnInfo(name = "size_bytes")
    val sizeBytes: Long = 0L,
    @ColumnInfo(name = "duration_ms")
    val durationMs: Long? = null,
    @ColumnInfo(name = "local_path")
    val localPath: String? = null,
    @ColumnInfo(name = "remote_url")
    val remoteUrl: String? = null,
    @ColumnInfo(name = "sync_status")
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant
)
