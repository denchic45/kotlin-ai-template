package com.denchic45.template.backend.project

import arrow.core.raise.Raise
import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.project.model.ProjectRequest
import com.denchic45.template.api.project.model.ProjectResponse
import com.denchic45.template.backend.core.database.table.ProjectEntity
import com.denchic45.template.backend.core.database.table.UserEntity
import com.denchic45.template.backend.core.database.transaction.dbQuery
import com.denchic45.template.backend.core.database.transaction.dbTransaction
import com.denchic45.template.backend.project.mapper.toResponse
import kotlin.time.Clock

class ProjectRepository {

    context(raise: Raise<ApiError>)
    fun requireExists(userId: Long, id: ProjectId): Unit = dbQuery {
        ProjectEntity.requireExists(userId, id)
    }

    fun checkExists(userId: Long, id: ProjectId): Boolean = dbQuery {
        ProjectEntity.findByUser(id.value, userId) != null
    }

    context(raise: Raise<ApiError>)
    fun findById(userId: Long, id: ProjectId): ProjectResponse = dbQuery {
        ProjectEntity.get(userId, id).toResponse()
    }

    context(raise: Raise<ApiError>)
    fun findByUserId(
        userId: Long,
        offset: Int = 0,
        limit: Int = 50
    ): List<ProjectResponse> = dbQuery {
        ProjectEntity.findByUser(userId, offset, limit).map { it.toResponse() }
    }

    context(raise: Raise<ApiError>)
    fun add(userId: Long, request: ProjectRequest): ProjectResponse = dbTransaction {
        val user = UserEntity.get(userId)
        val now = Clock.System.now()

        val entity = ProjectEntity.new {
            this.user = user
            this.name = request.name
            this.description = request.description
            this.createdAt = now
            this.updatedAt = now
        }

        entity.toResponse()
    }

    context(raise: Raise<ApiError>)
    fun update(userId: Long, id: ProjectId, request: ProjectRequest): ProjectResponse = dbTransaction {
        val entity = ProjectEntity.get(userId, id)
        entity.name = request.name
        entity.description = request.description
        entity.updatedAt = Clock.System.now()
        entity.toResponse()
    }

    context(raise: Raise<ApiError>)
    fun remove(userId: Long, id: ProjectId): Unit = dbTransaction {
        val entity = ProjectEntity.get(userId, id)
        entity.delete()
    }
}
