package com.denchic45.template.core.ui.navigation

import com.denchic45.template.api.note.model.NoteContext
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.core.ui.navigation.router.Destination
import com.denchic45.template.core.ui.navigation.router.Modal
import com.denchic45.template.core.ui.navigation.router.TopLevelRoute
import kotlinx.serialization.Serializable


@Serializable
data object Splash : TopLevelRoute

@Serializable
data object Home : TopLevelRoute

@Serializable
data object Auth : TopLevelRoute

@Serializable
data object Register : Destination

@Serializable
data class NoteEditor(val noteId: NoteId? = null) : Destination

@Serializable
data class ProjectEditor(val projectId: ProjectId? = null) : Modal

@Serializable
data class TagEditor(val tagId: TagId? = null) : Modal

@Serializable
data class ProjectPicker(val selectedProjectId: ProjectId? = null) : Destination

@Serializable
data class TagPicker(val selectedTagIds: Set<TagId> = emptySet()) : Destination

@Serializable
data class TagPickerModal(val selectedTagIds: Set<TagId> = emptySet()) : Modal

@Serializable
data class ContextPickerModal(val initialContext: NoteContext) : Modal

@Serializable
data object Settings : Destination

@Serializable
data class Confirmation(
    val title: String,
    val text: String? = null,
    val confirmText: String? = null,
    val dismissText: String? = null,
    val isDestructive: Boolean = false
) : Modal

@Serializable
data class OverlayImages(val urls: List<String>, val initialIndex: Int) : Modal


val appTabs = listOf(
    Home
)