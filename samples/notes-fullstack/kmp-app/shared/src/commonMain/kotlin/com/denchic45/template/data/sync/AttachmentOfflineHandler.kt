package com.denchic45.template.data.sync

import arrow.core.left
import arrow.core.right
import com.denchic45.template.api.attachment.AttachmentApi
import com.denchic45.template.api.attachment.model.AttachmentId
import com.denchic45.template.api.error.UnknownError
import com.denchic45.template.api.response.ApiResult
import com.denchic45.template.api.response.EmptyApiResult
import com.denchic45.template.core.storage.AttachmentFileStorage
import com.denchic45.template.data.database.AppDatabase
import com.denchic45.template.data.database.dao.NoteAttachmentDao
import com.denchic45.template.data.database.dao.NoteDao
import com.denchic45.template.data.database.entity.NoteAttachmentEntity
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.KSerializer

class AttachmentOfflineHandler(
    private val attachmentApi: AttachmentApi,
    private val noteAttachmentDao: NoteAttachmentDao,
    private val noteDao: NoteDao,
    private val attachmentFileStorage: AttachmentFileStorage,
    database: AppDatabase,
) : OfflineEntityHandler<AttachmentId, NoteAttachmentEntity>(database, database.syncQueueDao()) {

    override val serializer: KSerializer<NoteAttachmentEntity> = NoteAttachmentEntity.serializer()
    override val idSerializer: KSerializer<AttachmentId> = AttachmentId.serializer()

    override suspend fun localSave(id: AttachmentId, data: NoteAttachmentEntity, status: SyncStatus) {
        noteAttachmentDao.upsert(data.copy(id = id, syncStatus = status))
    }

    override suspend fun localDelete(id: AttachmentId, status: SyncStatus) {
        noteAttachmentDao.markDeleted(id, status)
    }

    override suspend fun onCascadeDeleteLocal(id: AttachmentId) {
        noteAttachmentDao.deleteById(id)
    }

    override suspend fun onCascadeCleanup(id: AttachmentId, content: String) {
        if (content.isBlank()) return
        val entity = runCatching { deserialize(content) }.getOrNull() ?: return
        entity.localPath?.let { attachmentFileStorage.deleteFile(it) }
    }

    override suspend fun remoteCreate(id: AttachmentId, data: NoteAttachmentEntity): ApiResult<NoteAttachmentEntity> {
        val serverNoteId = noteDao.getServerId(data.noteId)
            ?: return UnknownError(
                httpCodeValue = HttpStatusCode.ServiceUnavailable.value,
                message = "Parent note ${data.noteId} is not synced yet",
            ).left()

        val localPath = data.localPath
        if (localPath == null || !attachmentFileStorage.exists(localPath)) {
            return UnknownError(
                httpCodeValue = HttpStatusCode.BadRequest.value,
                message = "Local attachment file missing for $id",
            ).left()
        }

        val bytes = attachmentFileStorage.readBytes(localPath)
        return attachmentApi.upload(
            noteId = serverNoteId,
            fileName = data.fileName,
            contentType = data.mimeType,
            bytes = bytes,
            durationMs = data.durationMs,
        ).map { response ->
            data.copy(
                id = id,
                serverId = response.id,
                fileName = response.fileName,
                mimeType = response.mimeType,
                sizeBytes = response.sizeBytes,
                durationMs = response.durationMs,
                remoteUrl = response.downloadUrl,
                syncStatus = SyncStatus.SYNCED,
            )
        }
    }

    override suspend fun remoteUpdate(id: AttachmentId, data: NoteAttachmentEntity): ApiResult<NoteAttachmentEntity> {
        return data.right()
    }

    override suspend fun remoteDelete(id: AttachmentId): EmptyApiResult {
        val entity = noteAttachmentDao.getById(id) ?: return Unit.right()
        val serverId = entity.serverId
        val remoteResult: EmptyApiResult = if (serverId != null) {
            attachmentApi.delete(serverId).fold(
                ifLeft = { error ->
                    if (error.httpCode == HttpStatusCode.NotFound) Unit.right() else error.left()
                },
                ifRight = { Unit.right() },
            )
        } else {
            Unit.right()
        }

        return remoteResult.onRight {
            noteAttachmentDao.deleteById(id)
            entity.localPath?.let { attachmentFileStorage.deleteFile(it) }
        }
    }
}
