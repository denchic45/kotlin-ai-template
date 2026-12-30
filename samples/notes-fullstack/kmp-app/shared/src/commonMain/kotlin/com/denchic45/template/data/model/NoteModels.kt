package com.denchic45.template.data.model

import com.denchic45.template.api.note.model.NoteColor
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.tag.model.TagId
import kotlinx.datetime.LocalDateTime

data class CreateNote(
    val title: String,
    val content: String,
    val projectId: ProjectId? = null,
    val tagIds: List<TagId> = emptyList(),
    val isPinned: Boolean = false,
    val reminder: LocalDateTime? = null,
    val color: NoteColor? = null
)

data class UpdateNote(
    val title: String,
    val content: String,
    val projectId: ProjectId? = null,
    val tagIds: List<TagId>,
    val isPinned: Boolean,
    val isArchived: Boolean = false,
    val reminder: LocalDateTime? = null,
    val color: NoteColor? = null
)
