package com.denchic45.template.features.tags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.api.tag.model.TagRequest
import com.denchic45.template.api.tag.model.TagResponse
import com.denchic45.template.core.presentation.handlers.ErrorHandler
import com.denchic45.template.core.presentation.handlers.EventHandler
import com.denchic45.template.core.presentation.handlers.UIEvent
import com.denchic45.template.core.presentation.model.UiText
import com.denchic45.template.core.resource.CacheableResource
import com.denchic45.template.core.resource.getValueOrNull
import com.denchic45.template.core.resource.isLoading
import com.denchic45.template.core.resource.stateInCacheableResource
import com.denchic45.template.core.ui.navigation.Confirmation
import com.denchic45.template.core.ui.navigation.TagEditor
import com.denchic45.template.core.ui.navigation.router.Confirmed
import com.denchic45.template.core.ui.navigation.router.Router
import com.denchic45.template.core.ui.navigation.router.TagsSelectedResult
import com.denchic45.template.core.ui.navigation.router.push
import com.denchic45.template.data.repository.TagRepository
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_cancel
import com.denchic45.template.resources.tag_editor_action_delete
import com.denchic45.template.resources.tag_editor_delete_dialog_text
import com.denchic45.template.resources.tag_editor_delete_dialog_title
import com.denchic45.template.resources.tag_editor_deleted_toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

data class TagPickerUiState(
    val query: String = "",
    val tags: List<TagResponse> = emptyList(),
    val selectedTagIds: Set<TagId> = emptySet(),
    val isLoading: Boolean = false,
    val isCreating: Boolean = false,
    val canCreateTag: Boolean = false
)

class TagPickerViewModel(
    initialTagIds: Set<TagId>,
    private val router: Router,
    private val eventHandler: EventHandler,
    private val errorHandler: ErrorHandler,
    private val tagRepository: TagRepository
) : ViewModel(), ErrorHandler by errorHandler {

    private val _query = MutableStateFlow("")
    private val _selectedTagIds = MutableStateFlow(initialTagIds)
    private val _isCreating = MutableStateFlow(false)
    private val _tagsResource = tagRepository.findAll()
        .stateInCacheableResource(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CacheableResource.Loading
        )

    val uiState: StateFlow<TagPickerUiState> = combine(
        _query,
        _selectedTagIds,
        _tagsResource,
        _isCreating
    ) { query, selectedTagIds, tagsResource, isCreating ->
        val allTags = tagsResource.getValueOrNull() ?: emptyList()
        val trimmedQuery = query.trim()
        val filteredTags = if (trimmedQuery.isEmpty()) {
            allTags
        } else {
            allTags.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
        }
        val canCreateTag = trimmedQuery.isNotEmpty() &&
            allTags.none { it.name.equals(trimmedQuery, ignoreCase = true) }

        TagPickerUiState(
            query = query,
            tags = filteredTags,
            selectedTagIds = selectedTagIds,
            isLoading = tagsResource.isLoading() && allTags.isEmpty(),
            isCreating = isCreating,
            canCreateTag = canCreateTag
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TagPickerUiState(
            selectedTagIds = initialTagIds,
            isLoading = true
        )
    )

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
    }

    fun onClearQuery() {
        _query.value = ""
    }

    fun onToggleTag(tagId: TagId) {
        _selectedTagIds.update { current ->
            if (tagId in current) current - tagId else current + tagId
        }
    }

    fun onCreateTagClick() {
        val tagName = _query.value.trim()
        if (tagName.isEmpty() || _isCreating.value) return

        launchSafe {
            _isCreating.value = true
            try {
                tagRepository.add(
                    TagRequest(name = tagName)
                ).onRight { createdTag ->
                    _selectedTagIds.update { it + createdTag.id }
                    _query.value = ""
                }
            } finally {
                _isCreating.value = false
            }
        }
    }

    fun onAddTagClick() {
        router.popWithResult(TagsSelectedResult(_selectedTagIds.value))
        router.push(TagEditor(tagId = null))
    }

    fun onEditTagClick(tagId: TagId) {
        router.push(TagEditor(tagId = tagId))
    }

    fun onDeleteTagClick(tagId: TagId) {
        viewModelScope.launch {
            val confirmation = Confirmation(
                title = getString(Res.string.tag_editor_delete_dialog_title),
                text = getString(Res.string.tag_editor_delete_dialog_text),
                confirmText = getString(Res.string.tag_editor_action_delete),
                dismissText = getString(Res.string.common_action_cancel),
                isDestructive = true
            )
            router.push(confirmation)
            val confirmed = router.receiveResult<Confirmed>(from = confirmation)
            if (confirmed?.confirmed == true) {
                launchSafe {
                    tagRepository.remove(tagId).onRight {
                        _selectedTagIds.update { it - tagId }
                        eventHandler.sendEvent(
                            UIEvent.Toast(UiText.Resource(Res.string.tag_editor_deleted_toast))
                        )
                    }
                }
            }
        }
    }

    fun onApply() {
        router.sendResult(TagsSelectedResult(_selectedTagIds.value))
    }

    fun onBack() {
        router.popWithResult(TagsSelectedResult(_selectedTagIds.value))
    }
}
