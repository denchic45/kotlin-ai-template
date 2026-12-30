package com.denchic45.template.backend.project.mapper

import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.project.model.ProjectResponse
import com.denchic45.template.backend.core.database.table.ProjectEntity
fun ProjectEntity.toResponse(): ProjectResponse = ProjectResponse(
    id = ProjectId(id.value),
    name = name,
    description = description
)
