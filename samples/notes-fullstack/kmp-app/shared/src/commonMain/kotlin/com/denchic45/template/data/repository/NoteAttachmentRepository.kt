package com.denchic45.template.data.repository

import com.denchic45.template.api.attachment.AttachmentApi
import com.denchic45.template.api.attachment.model.AttachmentId
import com.denchic45.template.api.attachment.model.AttachmentType
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.core.config.AppConfig
import com.denchic45.template.core.network.safeFetch
import com.denchic45.template.core.storage.AttachmentFileStorage
import com.denchic45.template.core.util.createLogger
import com.denchic45.template.data.database.dao.NoteAttachmentDao
import com.denchic45.template.data.database.dao.NoteDao
import com.denchic45.template.data.database.entity.NoteAttachmentEntity
import com.denchic45.template.data.model.NoteAttachment
import com.denchic45.template.data.sync.AttachmentOfflineHandler
import com.denchic45.template.data.sync.NoteOfflineHandler
import com.denchic45.template.data.sync.SyncStatus
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

class NoteAttachmentRepository(
    private val noteAttachmentDao: NoteAttachmentDao,
    private val noteDao: NoteDao,
    private val attachmentApi: AttachmentApi,
    private val attachmentHandler: AttachmentOfflineHandler,
    private val noteHandler: NoteOfflineHandler,
    private val attachmentFileStorage: AttachmentFileStorage,
    private val httpClient: HttpClient,
    private val appConfig: AppConfig,
) {
    private val logger = createLogger()

    fun observeByNoteId(noteId: NoteId): Flow<List<NoteAttachment>> =
        noteAttachmentDao.observeByNoteId(noteId).map { list -> list.map { it.toModel() } }

    fun observeAllGroupedByNote(): Flow<Map<NoteId, List<NoteAttachment>>> =
        noteAttachmentDao.observeAll().map { list ->
            list.map { it.toModel() }.groupBy { requireNotNull(it.noteId) }
        }

    suspend fun refreshForNote(noteId: NoteId) {
        val serverNoteId = noteDao.getServerId(noteId) ?: return
        safeFetch { attachmentApi.getByNoteId(serverNoteId) }
            .onLeft { failure ->
                logger.w { "Failed to refresh attachments for note $noteId: $failure" }
            }
            .onRight { remoteList ->
                val localRows = noteAttachmentDao.getByNoteId(noteId)
                val localByServerId = localRows
                    .filter { it.serverId != null }
                    .associateBy { it.serverId!! }
                val remoteServerIds = remoteList.map { it.id }.toSet()

                val toUpsert = remoteList.map { remote ->
                    val existing = localByServerId[remote.id]
                    if (existing != null && existing.syncStatus == SyncStatus.PENDING_DELETE) {
                        existing
                    } else {
                        NoteAttachmentEntity(
                            id = existing?.id ?: remote.id,
                            serverId = remote.id,
                            noteId = noteId,
                            type = remote.type,
                            fileName = remote.fileName,
                            mimeType = remote.mimeType,
                            sizeBytes = remote.sizeBytes,
                            durationMs = remote.durationMs,
                            localPath = existing?.localPath,
                            remoteUrl = remote.downloadUrl,
                            syncStatus = SyncStatus.SYNCED,
                            createdAt = remote.createdAt,
                        )
                    }
                }

                if (toUpsert.isNotEmpty()) {
                    noteAttachmentDao.upsertAll(toUpsert)
                }

                // Delete local SYNCED attachments that no longer exist on the server
                localRows
                    .filter { it.syncStatus == SyncStatus.SYNCED && it.serverId != null && it.serverId !in remoteServerIds }
                    .forEach { removed ->
                        noteAttachmentDao.deleteById(removed.id)
                        removed.localPath?.let { attachmentFileStorage.deleteFile(it) }
                    }
            }
    }

    suspend fun saveCapturedPhoto(
        noteId: NoteId?,
        tempPhotoPath: String,
        mimeType: String = "image/jpeg",
    ): NoteAttachment {
        val rawBytes = attachmentFileStorage.readBytes(tempPhotoPath)
        return savePhotoBytes(
            noteId = noteId,
            rawBytes = rawBytes,
            tempPhotoPath = tempPhotoPath,
            fileName = null,
            mimeType = mimeType,
        )
    }

    suspend fun savePhotoBytes(
        noteId: NoteId?,
        rawBytes: ByteArray,
        tempPhotoPath: String? = null,
        fileName: String? = null,
        mimeType: String = "image/jpeg",
    ): NoteAttachment {
        val attachmentId = AttachmentId.random()
        val resolvedFileName = fileName?.takeIf { it.isNotBlank() }?.let { name ->
            val base = name.substringBeforeLast('.')
            "$base.jpg"
        } ?: "photo_${attachmentId.value}.jpg"

        val savedPath = attachmentFileStorage.saveCompressedPhotoBytes(
            attachmentId = attachmentId.value.toString(),
            rawBytes = rawBytes,
            tempSourcePathToDelete = tempPhotoPath,
        )
        val sizeBytes = attachmentFileStorage.fileSize(savedPath)
        val now = Clock.System.now()

        val entity = NoteAttachmentEntity(
            id = attachmentId,
            serverId = null,
            noteId = noteId ?: NoteId(attachmentId.value),
            type = AttachmentType.IMAGE,
            fileName = resolvedFileName,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            durationMs = null,
            localPath = savedPath,
            remoteUrl = null,
            syncStatus = SyncStatus.PENDING_CREATE,
            createdAt = now,
        )

        if (noteId != null) {
            attachmentHandler.create(
                id = attachmentId,
                entity = entity.copy(noteId = noteId),
                dependsOn = noteHandler.dependency(noteId),
            )
        }

        return entity.copy(noteId = noteId ?: entity.noteId).toModel(noteIdOverride = noteId)
    }

    suspend fun saveRecordedAudio(
        noteId: NoteId?,
        tempAudioPath: String,
        durationMs: Long,
        mimeType: String = "audio/mp4",
    ): NoteAttachment {
        val attachmentId = AttachmentId.random()
        val ext = extensionFromMime(mimeType)
        val fileName = "voice_${attachmentId.value}.$ext"
        val savedPath = attachmentFileStorage.saveAudioFile(
            attachmentId = attachmentId.value.toString(),
            sourcePath = tempAudioPath,
            extension = ext,
            deleteSource = true,
        )
        return persistNewAudio(
            attachmentId = attachmentId,
            noteId = noteId,
            fileName = fileName,
            mimeType = mimeType,
            savedPath = savedPath,
            durationMs = durationMs,
        )
    }

    suspend fun savePickedAudio(
        noteId: NoteId?,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        durationMs: Long? = null,
    ): NoteAttachment {
        val attachmentId = AttachmentId.random()
        val ext = fileName.substringAfterLast('.', missingDelimiterValue = extensionFromMime(mimeType))
            .lowercase()
            .ifBlank { extensionFromMime(mimeType) }
        val savedPath = attachmentFileStorage.saveAudioBytes(
            attachmentId = attachmentId.value.toString(),
            bytes = bytes,
            extension = ext,
        )
        return persistNewAudio(
            attachmentId = attachmentId,
            noteId = noteId,
            fileName = fileName,
            mimeType = mimeType,
            savedPath = savedPath,
            durationMs = durationMs,
        )
    }

    private suspend fun persistNewAudio(
        attachmentId: AttachmentId,
        noteId: NoteId?,
        fileName: String,
        mimeType: String,
        savedPath: String,
        durationMs: Long?,
    ): NoteAttachment {
        val sizeBytes = attachmentFileStorage.fileSize(savedPath)
        val entity = NoteAttachmentEntity(
            id = attachmentId,
            serverId = null,
            noteId = noteId ?: NoteId(attachmentId.value),
            type = AttachmentType.AUDIO,
            fileName = fileName,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            durationMs = durationMs,
            localPath = savedPath,
            remoteUrl = null,
            syncStatus = SyncStatus.PENDING_CREATE,
            createdAt = Clock.System.now(),
        )
        if (noteId != null) {
            attachmentHandler.create(
                id = attachmentId,
                entity = entity.copy(noteId = noteId),
                dependsOn = noteHandler.dependency(noteId),
            )
        }
        return entity.copy(noteId = noteId ?: entity.noteId).toModel(noteIdOverride = noteId)
    }

    suspend fun ensureLocalFile(attachment: NoteAttachment): String? {
        val existingPath = attachment.localPath
        if (existingPath != null && attachmentFileStorage.exists(existingPath)) {
            return existingPath
        }
        val remote = attachment.remoteUrl ?: return null
        val fullUrl = if (remote.startsWith("http://") || remote.startsWith("https://")) {
            remote
        } else {
            "${appConfig.apiBaseUrl.trimEnd('/')}/${remote.trimStart('/')}"
        }

        val bytes = runCatching {
            val response = httpClient.get(fullUrl)
            if (!response.status.isSuccess()) return null
            response.body<ByteArray>()
        }.getOrElse { error ->
            logger.w(error) { "Failed to download attachment ${attachment.id}" }
            return null
        }

        val ext = extensionFromMime(attachment.mimeType)
        val savedPath = attachmentFileStorage.downloadToLocal(
            attachmentId = attachment.id.value.toString(),
            extension = ext,
            bytes = bytes,
        )
        val noteId = attachment.noteId
        if (noteId != null) {
            noteAttachmentDao.upsert(attachment.copy(localPath = savedPath).toEntity(noteId))
        }
        return savedPath
    }

    private fun extensionFromMime(mimeType: String): String = when (mimeType.lowercase()) {
        "audio/mp4" -> "m4a"
        "audio/mpeg" -> "mp3"
        "audio/ogg" -> "ogg"
        "audio/wav" -> "wav"
        "image/png" -> "png"
        "image/webp" -> "webp"
        else -> "jpg"
    }

    suspend fun attachPendingToNote(noteId: NoteId, attachments: List<NoteAttachment>) {
        if (attachments.isEmpty()) return
        val noteDep = noteHandler.dependency(noteId)
        attachments.forEach { attachment ->
            val entity = attachment.toEntity(noteId).copy(syncStatus = SyncStatus.PENDING_CREATE)
            attachmentHandler.create(entity.id, entity, dependsOn = noteDep)
        }
    }

    suspend fun retryAttachment(attachment: NoteAttachment) {
        val noteId = attachment.noteId ?: return
        val entity = attachment.toEntity(noteId).copy(syncStatus = SyncStatus.PENDING_CREATE)
        attachmentHandler.retry(
            id = entity.id,
            entity = entity,
            dependsOn = noteHandler.dependency(noteId),
        )
    }

    suspend fun deleteAttachment(attachment: NoteAttachment) {
        val noteId = attachment.noteId
        if (noteId != null) {
            attachmentHandler.delete(attachment.id, attachment.toEntity(noteId))
        } else {
            attachment.localPath?.let { attachmentFileStorage.deleteFile(it) }
        }
    }

    suspend fun deleteTempFile(path: String) {
        attachmentFileStorage.deleteFile(path)
    }

    suspend fun deleteAllForNote(noteId: NoteId) {
        val existing = noteAttachmentDao.getByNoteId(noteId)
        noteAttachmentDao.deleteByNoteId(noteId)
        existing.forEach { entity ->
            entity.localPath?.let { attachmentFileStorage.deleteFile(it) }
        }
    }

    suspend fun clearAll() {
        noteAttachmentDao.clearAll()
        attachmentFileStorage.clearAll()
    }

    private fun NoteAttachmentEntity.toModel(noteIdOverride: NoteId? = noteId): NoteAttachment {
        val resolvedUri = localPath?.let { path ->
            if (path.startsWith("file://")) path else "file://$path"
        } ?: remoteUrl?.let { url ->
            if (url.startsWith("http://") || url.startsWith("https://")) {
                url
            } else {
                "${appConfig.apiBaseUrl.trimEnd('/')}/${url.trimStart('/')}"
            }
        }

        return NoteAttachment(
            id = id,
            serverId = serverId,
            noteId = noteIdOverride,
            type = type,
            fileName = fileName,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            durationMs = durationMs,
            localPath = localPath,
            remoteUrl = remoteUrl,
            syncStatus = syncStatus,
            createdAt = createdAt,
            displayUri = resolvedUri,
        )
    }

    private fun NoteAttachment.toEntity(noteId: NoteId): NoteAttachmentEntity = NoteAttachmentEntity(
        id = id,
        serverId = serverId,
        noteId = noteId,
        type = type,
        fileName = fileName,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        durationMs = durationMs,
        localPath = localPath,
        remoteUrl = remoteUrl,
        syncStatus = syncStatus,
        createdAt = createdAt,
    )
}
