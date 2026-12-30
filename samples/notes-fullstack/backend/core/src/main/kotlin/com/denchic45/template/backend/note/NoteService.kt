package com.denchic45.template.backend.note

import arrow.core.raise.Raise
import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.note.model.NoteFilter
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.note.model.NoteRequest
import com.denchic45.template.api.note.model.NoteResponse
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.backend.core.database.transaction.dbQuery
import com.denchic45.template.backend.core.database.transaction.dbTransaction
import kotlinx.datetime.LocalDateTime

class NoteService(
    private val noteRepository: NoteRepository
) {

    context(raise: Raise<ApiError>)
    fun findByUserId(
        userId: Long,
        offset: Int,
        limit: Int,
        filter: NoteFilter = NoteFilter()
    ): List<NoteResponse> = dbQuery {
        noteRepository.findFiltered(userId, offset, limit, filter)
    }

    context(raise: Raise<ApiError>)
    fun findById(userId: Long, id: NoteId): NoteResponse = dbQuery {
        noteRepository.findById(userId, id)
    }

    context(raise: Raise<ApiError>)
    fun add(
        userId: Long,
        request: NoteRequest,
        isArchived: Boolean = false,
        isDeleted: Boolean = false,
        tagIds: List<TagId> = emptyList()
    ): NoteResponse = dbTransaction {
        noteRepository.add(
            userId = userId,
            request = request,
            tagIds = tagIds,
            isArchived = isArchived,
            isDeleted = isDeleted
        )
    }

    context(raise: Raise<ApiError>)
    fun update(
        userId: Long,
        id: NoteId,
        request: NoteRequest
    ): NoteResponse = dbTransaction {
        noteRepository.update(userId, id, request)
    }

    context(raise: Raise<ApiError>)
    fun updatePinned(userId: Long, id: NoteId, isPinned: Boolean): NoteResponse = dbTransaction {
        noteRepository.updatePinned(userId, id, isPinned)
    }

    context(raise: Raise<ApiError>)
    fun updateArchived(userId: Long, id: NoteId, isArchived: Boolean): NoteResponse = dbTransaction {
        noteRepository.updateArchived(userId, id, isArchived)
    }

    context(raise: Raise<ApiError>)
    fun updateDeleted(userId: Long, id: NoteId, isDeleted: Boolean): NoteResponse = dbTransaction {
        noteRepository.updateDeleted(userId, id, isDeleted)
    }

    context(raise: Raise<ApiError>)
    fun updateReminder(userId: Long, id: NoteId, reminder: LocalDateTime?): NoteResponse = dbTransaction {
        noteRepository.updateReminder(userId, id, reminder)
    }

    context(raise: Raise<ApiError>)
    fun updateTags(userId: Long, id: NoteId, tagIds: List<TagId>): NoteResponse = dbTransaction {
        noteRepository.updateTags(userId, id, tagIds)
    }

    context(raise: Raise<ApiError>)
    fun remove(userId: Long, id: NoteId): Unit = dbTransaction {
        noteRepository.remove(userId, id)
    }
}
