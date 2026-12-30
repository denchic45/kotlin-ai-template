package com.denchic45.template.features.home

import com.denchic45.template.api.note.model.NoteContext
import com.denchic45.template.api.note.model.NoteFilter
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.note.model.NoteResponse
import com.denchic45.template.api.profile.model.UserPersonality
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.api.tag.model.TagResponse
import com.denchic45.template.core.paginator.PageState
import com.denchic45.template.data.model.NoteAttachment

sealed interface HomePicker {
    data class Context(val selected: NoteContext) : HomePicker
    data class Tags(val selectedIds: Set<TagId>) : HomePicker
}

data class HomeUiState(
    val filter: NoteFilter = NoteFilter(),
    val selectedTags: List<TagResponse> = emptyList(),
    val tagsById: Map<TagId, TagResponse> = emptyMap(),
    val attachmentsByNoteId: Map<NoteId, List<NoteAttachment>> = emptyMap(),
    val user: UserPersonality? = null,
    val notes: List<NoteResponse> = emptyList(),
    val searchNotes: List<NoteResponse> = emptyList(),
    val pinnedNotes: List<NoteResponse> = emptyList(),
    val otherNotes: List<NoteResponse> = emptyList(),
    val isLoading: Boolean = false,
    val isSearching: Boolean = false,
    val isSearchExpanded: Boolean = false,
    val activePicker: HomePicker? = null,
    val appendState: PageState = PageState.None,
    val prependState: PageState = PageState.None
)
