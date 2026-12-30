package com.denchic45.template.api.note.model

import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.tag.model.TagId
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class NoteResponse(
    val id: NoteId,
    val title: String,
    val content: String,
    val projectId: ProjectId? = null,
    val tagIds: List<TagId>,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val isDeleted: Boolean,
    val reminder: LocalDateTime? = null,
    val color: NoteColor? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)
