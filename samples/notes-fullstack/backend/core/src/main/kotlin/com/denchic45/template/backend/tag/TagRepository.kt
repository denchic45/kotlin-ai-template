package com.denchic45.template.backend.tag

import arrow.core.raise.Raise
import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.api.tag.model.TagRequest
import com.denchic45.template.api.tag.model.TagResponse
import com.denchic45.template.backend.core.database.table.TagEntity
import com.denchic45.template.backend.core.database.table.UserEntity
import com.denchic45.template.backend.core.database.transaction.dbQuery
import com.denchic45.template.backend.core.database.transaction.dbTransaction
import com.denchic45.template.backend.tag.mapper.toResponse
import kotlin.time.Clock

class TagRepository {

    context(raise: Raise<ApiError>)
    fun requireExists(userId: Long, id: TagId): Unit = dbQuery {
        TagEntity.requireExists(userId, id)
    }

    context(raise: Raise<ApiError>)
    fun requireExists(userId: Long, ids: List<TagId>): Unit = dbQuery {
        TagEntity.requireExists(userId, ids)
    }

    fun checkExists(userId: Long, id: TagId): Boolean = dbQuery {
        TagEntity.findByUser(id.value, userId) != null
    }

    context(raise: Raise<ApiError>)
    fun findById(userId: Long, id: TagId): TagResponse = dbQuery {
        TagEntity.get(userId, id).toResponse()
    }

    context(raise: Raise<ApiError>)
    fun findByIds(userId: Long, ids: List<TagId>): List<TagResponse> = dbQuery {
        TagEntity.get(userId, ids).map { it.toResponse() }
    }

    context(raise: Raise<ApiError>)
    fun findByUserId(userId: Long): List<TagResponse> = dbQuery {
        TagEntity.findByUser(userId).map { it.toResponse() }
    }

    context(raise: Raise<ApiError>)
    fun add(userId: Long, request: TagRequest): TagResponse = dbTransaction {
        val user = UserEntity[userId]
        val now = Clock.System.now()

        val entity = TagEntity.new {
            this.user = user
            this.name = request.name
            this.createdAt = now
            this.updatedAt = now
        }

        entity.toResponse()
    }

    context(raise: Raise<ApiError>)
    fun update(userId: Long, id: TagId, request: TagRequest): TagResponse = dbTransaction {
        val entity = TagEntity.get(userId, id)
        entity.name = request.name
        entity.updatedAt = Clock.System.now()
        entity.toResponse()
    }

    context(raise: Raise<ApiError>)
    fun remove(userId: Long, id: TagId): Unit = dbTransaction {
        val entity = TagEntity.get(userId, id)
        entity.delete()
    }
}
