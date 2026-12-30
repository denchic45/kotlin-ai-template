package com.denchic45.template.api.note.model

import com.denchic45.template.api.tag.model.TagId

data class NoteFilter(
    val searchQuery: String = "",
    val context: NoteContext = NoteContext.All,
    val selectedTagIds: Set<TagId> = emptySet(),
    val hasReminderOnly: Boolean = false,
    val sortOrder: SortOrder = SortOrder.CREATED_DESC
) {
    val hasActiveFilters: Boolean
        get() = context !is NoteContext.All || selectedTagIds.isNotEmpty() || hasReminderOnly
}