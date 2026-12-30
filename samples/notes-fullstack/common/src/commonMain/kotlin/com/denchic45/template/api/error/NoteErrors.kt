package com.denchic45.template.api.error

import com.denchic45.template.api.note.model.NoteId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


sealed interface NoteError : ApiError {
    val noteId: NoteId
}

@SerialName("note_not_found")
@Serializable
data class NoteNotFound(override val noteId: NoteId) : NotFoundError, NoteError {
    override val message: String = "Note not Found"
}