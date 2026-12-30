package com.denchic45.template.api.project.model

import kotlinx.serialization.Serializable

@Serializable
data class ProjectRequest(
    val name: String,
    val description: String
)
