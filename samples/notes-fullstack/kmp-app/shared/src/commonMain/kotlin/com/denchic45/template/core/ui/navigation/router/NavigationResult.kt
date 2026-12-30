package com.denchic45.template.core.ui.navigation.router

import com.denchic45.template.api.note.model.NoteContext
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.tag.model.TagId
import kotlinx.serialization.Serializable

sealed interface NavigationResult

@Serializable
data class Confirmed(val confirmed: Boolean) : NavigationResult

@Serializable
data class LatestPhotoIndex(val index: Int) : NavigationResult

@Serializable
data class ContextSelectedResult(val context: NoteContext) : NavigationResult

@Serializable
data class ProjectSelectedResult(val projectId: ProjectId?) : NavigationResult

@Serializable
data class ProjectSavedResult(val projectId: ProjectId) : NavigationResult

@Serializable
data class TagsSelectedResult(val tagIds: Set<TagId>) : NavigationResult

@Serializable
data class TagSavedResult(val tagId: TagId) : NavigationResult
