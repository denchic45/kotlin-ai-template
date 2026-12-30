package com.denchic45.template.api.note.model

import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.tag.model.TagId
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

@Serializable
data class NoteRequest(
    val title: String,
    val content: String,
    val projectId: ProjectId? = null,
    val tagIds: List<TagId> = emptyList(),
    val reminder: LocalDateTime? = null,
    val isPinned: Boolean = false,
    val color: NoteColor? = null
)
