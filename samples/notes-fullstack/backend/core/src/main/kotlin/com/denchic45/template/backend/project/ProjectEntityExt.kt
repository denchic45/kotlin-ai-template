package com.denchic45.template.backend.project

import arrow.core.raise.Raise
import arrow.core.raise.ensureNotNull
import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.error.ProjectNotFound
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.backend.core.database.table.ProjectEntity

context(raise: Raise<ApiError>)
fun ProjectEntity.Companion.get(userId: Long, id: ProjectId): ProjectEntity =
    raise.ensureNotNull(findByUser(id.value, userId)) { ProjectNotFound(id) }

context(raise: Raise<ApiError>)
fun ProjectEntity.Companion.requireExists(userId: Long, id: ProjectId): Unit {
    get(userId, id)
}
