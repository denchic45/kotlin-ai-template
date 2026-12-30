package com.denchic45.template.data.sync

import arrow.core.left
import arrow.core.right
import com.denchic45.template.api.error.UnknownError
import com.denchic45.template.api.note.NoteApi
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.note.model.NoteRequest
import com.denchic45.template.api.response.ApiResult
import com.denchic45.template.api.response.EmptyApiResult
import com.denchic45.template.data.database.AppDatabase
import com.denchic45.template.data.database.dao.NoteDao
import com.denchic45.template.data.database.entity.NoteEntity
import com.denchic45.template.data.mapper.toEntity
import kotlinx.serialization.KSerializer

class NoteOfflineHandler(
    private val noteApi: NoteApi,
    private val noteDao: NoteDao,
    database: AppDatabase
) : OfflineEntityHandler<NoteId, NoteEntity>(database, database.syncQueueDao()) {

    override val serializer: KSerializer<NoteEntity> = NoteEntity.serializer()
    override val idSerializer: KSerializer<NoteId> = NoteId.serializer()

    // Moving a note to Trash is a soft-delete; pending attachments must remain intact until deleteForever.
    override val cascadeCancelChildrenOnDelete: Boolean = false

    override suspend fun localSave(id: NoteId, data: NoteEntity, status: SyncStatus) {
        noteDao.upsert(data.copy(noteId = id, syncStatus = status))
    }

    override suspend fun localDelete(id: NoteId, status: SyncStatus) {
        noteDao.softDelete(id, status)
    }

    override suspend fun remoteCreate(id: NoteId, data: NoteEntity): ApiResult<NoteEntity> {
        val request = NoteRequest(
            title = data.title,
            content = data.content,
            projectId = data.projectId,
            tagIds = data.tagIds,
            reminder = data.reminder,
            isPinned = data.isPinned,
            color = data.color
        )
        return noteApi.create(request).map { response ->
            response.toEntity(globalIndex = data.globalIndex, localId = id)
        }
    }

    override suspend fun remoteUpdate(id: NoteId, data: NoteEntity): ApiResult<NoteEntity> {
        val serverId = data.serverId ?: noteDao.getServerId(id)
            ?: return UnknownError(0, "Server ID not found for note $id").left()
        val request = NoteRequest(
            title = data.title,
            content = data.content,
            projectId = data.projectId,
            tagIds = data.tagIds,
            reminder = data.reminder,
            isPinned = data.isPinned,
            color = data.color
        )
        return noteApi.update(serverId, request).map { response ->
            response.toEntity(globalIndex = data.globalIndex, localId = id)
        }
    }

    override suspend fun remoteDelete(id: NoteId): EmptyApiResult {
        val serverId = noteDao.getServerId(id) ?: return Unit.right()
        return noteApi.updateDeleted(serverId, isDeleted = true).map { }
    }
}