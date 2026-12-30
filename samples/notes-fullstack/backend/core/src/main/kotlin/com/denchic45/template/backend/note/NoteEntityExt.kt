package com.denchic45.template.backend.note

import arrow.core.raise.Raise
import arrow.core.raise.ensureNotNull
import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.error.NoteNotFound
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.backend.core.database.table.NoteEntity

context(raise: Raise<ApiError>)
fun NoteEntity.Companion.get(userId: Long, id: NoteId): NoteEntity {
    return raise.ensureNotNull(findByUser(id.value, userId)) { NoteNotFound(id) }
}

context(raise: Raise<ApiError>)
fun NoteEntity.Companion.requireExists(userId: Long, id: NoteId) = get(userId, id)

