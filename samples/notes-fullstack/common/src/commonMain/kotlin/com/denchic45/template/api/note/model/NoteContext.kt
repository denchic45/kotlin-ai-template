package com.denchic45.template.api.note.model

import com.denchic45.template.api.project.model.ProjectId
import kotlinx.serialization.Serializable

@Serializable
sealed interface NoteContext {
    @Serializable
    data object All : NoteContext
    @Serializable
    data object Inbox : NoteContext
    @Serializable
    data class Project(val id: ProjectId, val name: String) : NoteContext
    @Serializable
    data object Archive : NoteContext
    @Serializable
    data object Trash : NoteContext
}