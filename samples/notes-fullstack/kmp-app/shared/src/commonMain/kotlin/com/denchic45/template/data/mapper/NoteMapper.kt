package com.denchic45.template.data.mapper

import androidx.compose.ui.text.input.TextFieldValue
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.note.model.NoteResponse
import com.denchic45.template.data.database.entity.NoteEntity
import com.denchic45.template.data.sync.SyncStatus
import com.denchic45.template.features.noteeditor.NoteEditorDraft
import kotlin.uuid.Uuid

fun NoteResponse.toEntity(
    globalIndex: Int,
    localId: NoteId = NoteId(Uuid.random())
): NoteEntity = NoteEntity(
    noteId = localId,
    serverId = id,
    title = title,
    content = content,
    projectId = projectId,
    tagIds = tagIds,
    isPinned = isPinned,
    isArchived = isArchived,
    isDeleted = isDeleted,
    reminder = reminder,
    color = color,
    createdAt = createdAt,
    updatedAt = updatedAt,
    syncStatus = SyncStatus.SYNCED,
    globalIndex = globalIndex
)

fun NoteEntity.toNoteResponse(): NoteResponse = NoteResponse(
    id = noteId,
    title = title,
    content = content,
    projectId = projectId,
    tagIds = tagIds,
    isPinned = isPinned,
    isArchived = isArchived,
    isDeleted = isDeleted,
    reminder = reminder,
    color = color,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun List<NoteEntity>.toNoteResponses(): List<NoteResponse> = map { it.toNoteResponse() }

fun NoteResponse.toDraft(): NoteEditorDraft = NoteEditorDraft(
    title = TextFieldValue(title),
    content = TextFieldValue(content),
    projectId = projectId,
    tagIds = tagIds,
    isPinned = isPinned,
    isArchived = isArchived,
    isDeleted = isDeleted,
    reminder = reminder,
    color = color
)
