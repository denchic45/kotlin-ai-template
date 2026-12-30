package com.denchic45.template.data.repository

import arrow.core.Ior
import arrow.core.right
import com.denchic45.template.api.note.NoteApi
import com.denchic45.template.api.note.model.NoteContext
import com.denchic45.template.api.note.model.NoteFilter
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.note.model.NoteResponse
import com.denchic45.template.core.di.ApplicationScope
import com.denchic45.template.core.network.findData
import com.denchic45.template.core.network.observeData
import com.denchic45.template.core.network.safeFetch
import com.denchic45.template.core.notifications.ReminderScheduler
import com.denchic45.template.core.paginator.FetchStrategy
import com.denchic45.template.core.paginator.Paginator
import com.denchic45.template.core.presentation.error.Failure
import com.denchic45.template.data.EmptyRequestResult
import com.denchic45.template.data.RequestResult
import com.denchic45.template.data.database.AppDatabase
import com.denchic45.template.data.database.dao.NoteDao
import com.denchic45.template.data.database.entity.NoteEntity
import com.denchic45.template.data.database.withTransaction
import com.denchic45.template.data.getOrThrow
import com.denchic45.template.data.mapper.toEntity
import com.denchic45.template.data.mapper.toNoteResponse
import com.denchic45.template.data.model.CreateNote
import com.denchic45.template.data.model.NoteAttachment
import com.denchic45.template.data.model.UpdateNote
import com.denchic45.template.data.storage.AppSettingsStorage
import com.denchic45.template.data.sync.NoteOfflineHandler
import com.denchic45.template.data.sync.SyncManager
import com.denchic45.template.data.sync.SyncStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.uuid.Uuid

class NoteRepository(
    private val noteApi: NoteApi,
    private val noteDao: NoteDao,
    private val noteHandler: NoteOfflineHandler,
    private val database: AppDatabase,
    private val appScope: ApplicationScope,
    private val reminderScheduler: ReminderScheduler,
    private val appSettingsStorage: AppSettingsStorage,
    private val noteAttachmentRepository: NoteAttachmentRepository,
    private val syncManager: SyncManager
) {

    companion object {
        private const val NOTE_PAGE_SIZE = 20
    }

    suspend fun add(
        createNote: CreateNote,
        noteId: NoteId = NoteId(Uuid.random()),
        attachments: List<NoteAttachment> = emptyList()
    ): RequestResult<NoteResponse> {
        val id = noteId
        val now = Clock.System.now()
        val entity = NoteEntity(
            noteId = id,
            serverId = null,
            title = createNote.title,
            content = createNote.content,
            projectId = createNote.projectId,
            tagIds = createNote.tagIds,
            isPinned = createNote.isPinned,
            isArchived = false,
            isDeleted = false,
            reminder = createNote.reminder,
            color = createNote.color,
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING_CREATE,
            globalIndex = 0
        )

        return noteHandler.create(
            id = id,
            entity = entity,
            extraLocalWork = { noteDao.incrementGlobalIndexes() }
        ).map { it.toNoteResponse() }
            .onRight {
                if (attachments.isNotEmpty()) {
                    noteAttachmentRepository.attachPendingToNote(id, attachments)
                }
                syncReminder(it)
            }
    }

    suspend fun update(noteId: NoteId, updateNote: UpdateNote): RequestResult<NoteResponse> {
        val existing = noteDao.getById(noteId) ?: throw IllegalStateException("Note not found")
        val updatedEntity = existing.copy(
            title = updateNote.title,
            content = updateNote.content,
            projectId = updateNote.projectId,
            tagIds = updateNote.tagIds,
            isPinned = updateNote.isPinned,
            isArchived = updateNote.isArchived,
            reminder = updateNote.reminder,
            color = updateNote.color,
            updatedAt = Clock.System.now()
        )

        return noteHandler.update(noteId, updatedEntity)
            .map { it.toNoteResponse() }
            .onRight { syncReminder(it) }
    }

    suspend fun setArchived(noteId: NoteId, isArchived: Boolean): RequestResult<NoteResponse> {
        val existing = noteDao.getById(noteId) ?: throw IllegalStateException("Note not found")
        val serverId = existing.serverId ?: noteDao.getServerId(noteId)
        val result = if (serverId != null) {
            safeFetch { noteApi.updateArchived(serverId, isArchived) }
                .map { response ->
                    val entity = response.toEntity(globalIndex = existing.globalIndex, localId = noteId)
                    noteDao.upsert(entity)
                    entity.toNoteResponse()
                }
        } else {
            val updated = existing.copy(isArchived = isArchived, updatedAt = Clock.System.now())
            noteDao.upsert(updated)
            updated.toNoteResponse().right()
        }
        return result.onRight { syncReminder(it) }
    }

    private suspend fun syncReminder(note: NoteResponse) {
        val notificationsEnabled = appSettingsStorage.settings.first().notificationsEnabled
        val reminder = note.reminder
        if (notificationsEnabled && reminder != null && !note.isArchived && !note.isDeleted) {
            reminderScheduler.schedule(
                noteId = note.id,
                title = note.title,
                triggerAt = reminder
            )
        } else {
            reminderScheduler.cancel(note.id)
        }
    }

    fun addAsync(
        createNote: CreateNote,
        noteId: NoteId = NoteId(Uuid.random()),
        attachments: List<NoteAttachment> = emptyList()
    ) {
        appScope.launch { add(createNote, noteId, attachments) }
    }

    fun updateAsync(noteId: NoteId, updateNote: UpdateNote) {
        appScope.launch { update(noteId, updateNote) }
    }

    suspend fun restore(noteId: NoteId): RequestResult<NoteResponse> {
        val existing = noteDao.getById(noteId) ?: throw IllegalStateException("Note not found")
        val serverId = existing.serverId ?: noteDao.getServerId(noteId)
        val result = if (serverId != null) {
            safeFetch { noteApi.updateDeleted(serverId, isDeleted = false) }
                .map { response ->
                    val entity = response.toEntity(globalIndex = existing.globalIndex, localId = noteId)
                    noteDao.upsert(entity)
                    entity.toNoteResponse()
                }
        } else {
            val updated = existing.copy(isDeleted = false, updatedAt = Clock.System.now())
            noteDao.upsert(updated)
            updated.toNoteResponse().right()
        }
        return result.onRight { syncReminder(it) }
    }

    suspend fun deleteForever(noteId: NoteId): EmptyRequestResult {
        reminderScheduler.cancel(noteId)
        syncManager.cancelEntityAndChildren(noteHandler.key, noteHandler.serializeId(noteId))
        val existing = noteDao.getById(noteId) ?: return Unit.right()
        val serverId = existing.serverId ?: noteDao.getServerId(noteId)
        val result = if (serverId != null) {
            safeFetch { noteApi.delete(serverId) }
        } else {
            Unit.right()
        }
        return result.onRight {
            noteAttachmentRepository.deleteAllForNote(noteId)
            noteDao.delete(noteId)
        }
    }

    suspend fun remove(noteId: NoteId): EmptyRequestResult {
        reminderScheduler.cancel(noteId)
        val existing = noteDao.getById(noteId) ?: return Unit.right()

        return noteHandler.delete(noteId, existing).map { }
    }

    private suspend fun getGlobalIndex(
        noteId: NoteId
    ): Int = noteDao.getGlobalIndexOrNull(noteId) ?: -1

    suspend fun findById(noteId: NoteId): Ior<Failure, NoteResponse?> = findData(
        query = { noteDao.getById(noteId)?.toNoteResponse() },
        fetch = {
            val serverId = noteDao.getServerId(noteId)
            if (serverId != null) {
                noteApi.getById(serverId).map { it.copy(id = noteId) }
            } else {
                noteDao.getById(noteId)?.toNoteResponse().right()
            }
        }
    )

    fun observeById(
        noteId: NoteId
    ) = observeData(
        query = noteDao.observeById(noteId).map { it.toNoteResponse() },
        fetch = {
            val serverId = noteDao.getServerId(noteId) ?: return@observeData Unit.right()
            noteApi.getById(serverId)
                .onRight { noteResponse: NoteResponse ->
                    database.withTransaction {
                        noteDao.upsert(
                            noteResponse.toEntity(
                                globalIndex = getGlobalIndex(noteId),
                                localId = noteId
                            )
                        )
                    }
                }
        }
    )

    fun findPaged(filter: NoteFilter = NoteFilter()): Paginator<NoteResponse> = Paginator(
        pageSize = NOTE_PAGE_SIZE,
        observeLocalPages = { activePages ->
            val context = filter.context
            noteDao.observeByPages(
                pages = activePages,
                pageSize = NOTE_PAGE_SIZE,
                searchQuery = filter.searchQuery.takeIf { it.isNotBlank() },
                projectId = (context as? NoteContext.Project)?.id,
                isArchived = if (context is NoteContext.Archive) true else if (context is NoteContext.Trash) null else false,
                isDeleted = context is NoteContext.Trash,
                hasReminder = filter.hasReminderOnly,
                sortOrder = filter.sortOrder.name
            ).map { pageMap ->
                pageMap.mapValues { entry ->
                    entry.value.map { it.toNoteResponse() }
                }
            }
        },
        fetchPage = { page ->
            val offset = (page - 1) * NOTE_PAGE_SIZE
            safeFetch { noteApi.getList(offset, NOTE_PAGE_SIZE, filter) }
                .getOrThrow().let { notes: List<NoteResponse> ->
                    val serverIds = notes.map { it.id }
                    val localIdsByServerId = if (serverIds.isNotEmpty()) {
                        noteDao.getLocalIdsByServerIds(serverIds)
                    } else {
                        emptyMap()
                    }
                    val entities = notes.mapIndexed { index, note ->
                        note.toEntity(
                            globalIndex = offset + index,
                            localId = localIdsByServerId[note.id] ?: NoteId(Uuid.random())
                        )
                    }

                    val isUnfilteredAll = filter.context is NoteContext.All &&
                        filter.searchQuery.isBlank() &&
                        !filter.hasReminderOnly &&
                        filter.selectedTagIds.isEmpty()

                    if (isUnfilteredAll) {
                        noteDao.replacePage(
                            fromIndex = offset,
                            toIndex = offset + NOTE_PAGE_SIZE - 1,
                            entities = entities
                        )
                    } else {
                        noteDao.upsert(entities)
                    }

                    notes.size
                }
        },
        defaultStrategy = FetchStrategy.StaleWhileRevalidate
    )
}
