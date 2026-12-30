package com.denchic45.template.backend.note

import arrow.core.raise.Raise
import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.note.model.NoteFilter
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.note.model.NoteRequest
import com.denchic45.template.api.note.model.NoteResponse
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.backend.core.database.table.NoteEntity
import com.denchic45.template.backend.core.database.table.ProjectEntity
import com.denchic45.template.backend.core.database.table.TagEntity
import com.denchic45.template.backend.core.database.table.UserEntity
import com.denchic45.template.backend.core.database.transaction.dbQuery
import com.denchic45.template.backend.core.database.transaction.dbTransaction
import com.denchic45.template.backend.note.mapper.toResponse
import com.denchic45.template.backend.project.get
import com.denchic45.template.backend.tag.get
import kotlinx.datetime.LocalDateTime
import org.jetbrains.exposed.v1.jdbc.SizedCollection
import kotlin.time.Clock

class NoteRepository {

    context(raise: Raise<ApiError>)
    fun requireExists(userId: Long, id: NoteId): Unit = dbQuery {
        NoteEntity.requireExists(userId, id)
    }

    fun checkExists(userId: Long, id: NoteId): Boolean = dbQuery {
        NoteEntity.findByUser(id.value, userId) != null
    }

    context(raise: Raise<ApiError>)
    fun findById(userId: Long, id: NoteId): NoteResponse = dbQuery {
        NoteEntity.get(userId, id).toResponse()
    }

    context(raise: Raise<ApiError>)
    fun findFiltered(
        userId: Long,
        offset: Int,
        limit: Int,
        filter: NoteFilter = NoteFilter()
    ): List<NoteResponse> = dbQuery {
        NoteEntity.findFiltered(userId, offset, limit, filter).map { it.toResponse() }
    }

    context(raise: Raise<ApiError>)
    fun add(
        userId: Long,
        request: NoteRequest,
        tagIds: List<TagId> = emptyList(),
        isArchived: Boolean = false,
        isDeleted: Boolean = false
    ): NoteResponse = dbTransaction {
        val user = UserEntity[userId]
        val project = request.projectId?.let { ProjectEntity.get(userId, it) }
        val now = Clock.System.now()

        val entity = NoteEntity.new {
            this.user = user
            this.project = project
            this.title = request.title
            this.content = request.content
            this.reminder = request.reminder
            this.color = request.color?.name
            this.isPinned = request.isPinned
            this.isArchived = isArchived
            this.isDeleted = isDeleted
            this.createdAt = now
            this.updatedAt = now
        }

        val effectiveTagIds = tagIds.ifEmpty { request.tagIds }
        if (effectiveTagIds.isNotEmpty()) {
            val tags = TagEntity.get(userId, effectiveTagIds)
            entity.tags = SizedCollection(tags)
        }

        entity.toResponse()
    }

    context(raise: Raise<ApiError>)
    fun update(
        userId: Long,
        id: NoteId,
        request: NoteRequest
    ): NoteResponse = dbTransaction {
        val entity = NoteEntity.get(userId, id)
        val project = request.projectId?.let { ProjectEntity.get(userId, it) }

        entity.title = request.title
        entity.content = request.content
        entity.reminder = request.reminder
        entity.color = request.color?.name
        entity.isPinned = request.isPinned
        val tags = if (request.tagIds.isNotEmpty()) TagEntity.get(userId, request.tagIds) else emptyList()
        entity.tags = SizedCollection(tags)
        entity.project = project
        entity.updatedAt = Clock.System.now()

        entity.toResponse()
    }

    context(raise: Raise<ApiError>)
    fun updatePinned(userId: Long, id: NoteId, isPinned: Boolean): NoteResponse = dbTransaction {
        val entity = NoteEntity.get(userId, id)
        entity.isPinned = isPinned
        entity.updatedAt = Clock.System.now()
        entity.toResponse()
    }

    context(raise: Raise<ApiError>)
    fun updateArchived(userId: Long, id: NoteId, isArchived: Boolean): NoteResponse = dbTransaction {
        val entity = NoteEntity.get(userId, id)
        entity.isArchived = isArchived
        entity.updatedAt = Clock.System.now()
        entity.toResponse()
    }

    context(raise: Raise<ApiError>)
    fun updateDeleted(userId: Long, id: NoteId, isDeleted: Boolean): NoteResponse = dbTransaction {
        val entity = NoteEntity.get(userId, id)
        entity.isDeleted = isDeleted
        entity.updatedAt = Clock.System.now()
        entity.toResponse()
    }

    context(raise: Raise<ApiError>)
    fun updateReminder(userId: Long, id: NoteId, reminder: LocalDateTime?): NoteResponse = dbTransaction {
        val entity = NoteEntity.get(userId, id)
        entity.reminder = reminder
        entity.updatedAt = Clock.System.now()
        entity.toResponse()
    }

    context(raise: Raise<ApiError>)
    fun updateTags(userId: Long, id: NoteId, tagIds: List<TagId>): NoteResponse = dbTransaction {
        val entity = NoteEntity.get(userId, id)
        val tags = if (tagIds.isNotEmpty()) TagEntity.get(userId, tagIds) else emptyList()
        entity.tags = SizedCollection(tags)
        entity.updatedAt = Clock.System.now()
        entity.toResponse()
    }

    context(raise: Raise<ApiError>)
    fun remove(userId: Long, id: NoteId): Unit = dbTransaction {
        val entity = NoteEntity.get(userId, id)
        entity.delete()
    }
}
