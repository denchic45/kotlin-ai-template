package com.denchic45.template.backend.note.mapper

import com.denchic45.template.api.note.model.NoteColor
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.note.model.NoteResponse
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.backend.core.database.table.NoteEntity

fun NoteEntity.toResponse(): NoteResponse = NoteResponse(
    id = NoteId(id.value),
    title = title,
    content = content,
    projectId = project?.id?.value?.let { ProjectId(it) },
    tagIds = tags.map { TagId(it.id.value) },
    isPinned = isPinned,
    isArchived = isArchived,
    isDeleted = isDeleted,
    reminder = reminder,
    color = color?.let { NoteColor.valueOf(it) },
    createdAt = createdAt,
    updatedAt = updatedAt
)
