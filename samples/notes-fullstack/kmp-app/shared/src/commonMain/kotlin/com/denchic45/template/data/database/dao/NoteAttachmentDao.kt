package com.denchic45.template.data.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.denchic45.template.api.attachment.model.AttachmentId
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.data.database.entity.NoteAttachmentEntity
import com.denchic45.template.data.sync.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteAttachmentDao {
    @Query(
        "SELECT * FROM note_attachments " +
            "WHERE note_id = :noteId AND sync_status != 'PENDING_DELETE' " +
            "ORDER BY created_at ASC"
    )
    fun observeByNoteId(noteId: NoteId): Flow<List<NoteAttachmentEntity>>

    @Query("SELECT * FROM note_attachments WHERE sync_status != 'PENDING_DELETE' ORDER BY created_at ASC")
    fun observeAll(): Flow<List<NoteAttachmentEntity>>

    @Query("SELECT * FROM note_attachments WHERE note_id = :noteId ORDER BY created_at ASC")
    suspend fun getByNoteId(noteId: NoteId): List<NoteAttachmentEntity>

    @Query("SELECT * FROM note_attachments WHERE id = :id")
    suspend fun getById(id: AttachmentId): NoteAttachmentEntity?

    @Query("SELECT * FROM note_attachments WHERE server_id = :serverId")
    suspend fun getByServerId(serverId: AttachmentId): NoteAttachmentEntity?

    @Upsert
    suspend fun upsert(entity: NoteAttachmentEntity)

    @Upsert
    suspend fun upsertAll(entities: List<NoteAttachmentEntity>)

    @Query("UPDATE note_attachments SET sync_status = :status WHERE id = :id")
    suspend fun markDeleted(id: AttachmentId, status: SyncStatus)

    @Query("DELETE FROM note_attachments WHERE id = :id")
    suspend fun deleteById(id: AttachmentId)

    @Query("DELETE FROM note_attachments WHERE note_id = :noteId")
    suspend fun deleteByNoteId(noteId: NoteId)

    @Query("DELETE FROM note_attachments")
    suspend fun clearAll()
}
