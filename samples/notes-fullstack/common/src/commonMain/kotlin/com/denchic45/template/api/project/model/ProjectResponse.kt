package com.denchic45.template.api.project.model

import kotlinx.serialization.Serializable

@Serializable
data class ProjectResponse(
    val id: ProjectId,
    val name: String,
    val description: String
)
