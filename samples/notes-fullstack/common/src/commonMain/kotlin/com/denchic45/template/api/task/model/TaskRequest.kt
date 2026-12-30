package com.denchic45.template.api.task.model

import com.denchic45.template.api.project.model.ProjectId
import kotlinx.serialization.Serializable

@Serializable
data class TaskRequest(
    val projectId: ProjectId,
    val title: String,
    val description: String,
    val isCompleted: Boolean = false
)
