package com.denchic45.template.api.error

import com.denchic45.template.api.project.model.ProjectId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


sealed interface ProjectError : ApiError {
    val projectId: ProjectId
}

@SerialName("project_not_found")
@Serializable
data class ProjectNotFound(override val projectId: ProjectId) : NotFoundError, ProjectError {
    override val message: String = "Project not Found"
}