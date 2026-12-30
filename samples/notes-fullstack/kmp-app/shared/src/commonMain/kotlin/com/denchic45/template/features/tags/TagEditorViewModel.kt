package com.denchic45.template.features.tags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.api.tag.model.TagRequest
import com.denchic45.template.core.presentation.error.toUiError
import com.denchic45.template.core.presentation.handlers.ErrorHandler
import com.denchic45.template.core.presentation.handlers.EventHandler
import com.denchic45.template.core.presentation.handlers.LoadingMode
import com.denchic45.template.core.presentation.handlers.UIEvent
import com.denchic45.template.core.presentation.model.UiText
import com.denchic45.template.core.presentation.validator.Operator
import com.denchic45.template.core.presentation.validator.compositeValidator
import com.denchic45.template.core.ui.navigation.Confirmation
import com.denchic45.template.core.ui.navigation.router.Confirmed
import com.denchic45.template.core.ui.navigation.router.Router
import com.denchic45.template.core.ui.navigation.router.TagSavedResult
import com.denchic45.template.core.ui.navigation.router.pop
import com.denchic45.template.core.ui.navigation.router.push
import com.denchic45.template.data.repository.TagRepository
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_cancel
import com.denchic45.template.resources.tag_editor_action_delete
import com.denchic45.template.resources.tag_editor_created_toast
import com.denchic45.template.resources.tag_editor_delete_dialog_text
import com.denchic45.template.resources.tag_editor_delete_dialog_title
import com.denchic45.template.resources.tag_editor_deleted_toast
import com.denchic45.template.resources.tag_editor_name_error_empty
import com.denchic45.template.resources.tag_editor_updated_toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

data class TagEditorUiState(
    val name: String = "",
    val nameError: UiText? = null,
    val errorMessage: UiText? = null,
    val isEditMode: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false
)

class TagEditorViewModel(
    private val tagId: TagId?,
    private val router: Router,
    private val eventHandler: EventHandler,
    private val errorHandler: ErrorHandler,
    private val tagRepository: TagRepository
) : ViewModel(), ErrorHandler by errorHandler {

    private val _uiState = MutableStateFlow(
        TagEditorUiState(
            isEditMode = tagId != null,
            isLoading = tagId != null
        )
    )
    val uiState: StateFlow<TagEditorUiState> = _uiState.asStateFlow()

    private var isInitialized = tagId == null

    private val formValidator = compositeValidator {
        value(
            provider = { _uiState.value.name.trim() },
            operator = Operator.all()
        ) {
            onResult { isValid ->
                if (isValid) {
                    _uiState.update { it.copy(nameError = null) }
                }
            }
            check({ it.isNotBlank() }) { isValid ->
                if (!isValid) {
                    _uiState.update {
                        it.copy(nameError = UiText.Resource(Res.string.tag_editor_name_error_empty))
                    }
                }
            }
        }
    }

    init {
        if (tagId != null) {
            loadTag(tagId)
        }
    }

    private fun loadTag(id: TagId) {
        tagRepository.observeById(id)
            .onEach { result ->
                result.getOrNull()?.let { tag ->
                    if (!isInitialized) {
                        isInitialized = true
                        _uiState.update {
                            it.copy(
                                name = tag.name,
                                isLoading = false,
                                errorMessage = null
                            )
                        }
                    } else {
                        _uiState.update { it.copy(isLoading = false) }
                    }
                }

                result.leftOrNull()?.let { failure ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = failure.toUiError().message
                        )
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun onNameChange(name: String) {
        _uiState.update { it.copy(name = name, nameError = null, errorMessage = null) }
    }

    fun onSaveClick() {
        if (_uiState.value.isSaving || _uiState.value.isLoading) return

        formValidator.onValid {
            val request = TagRequest(name = _uiState.value.name.trim())
            launchSafe(
                loadingMode = LoadingMode.None,
                handler = { uiError ->
                    _uiState.update { it.copy(errorMessage = uiError.message) }
                    true
                }
            ) {
                _uiState.update { it.copy(isSaving = true, errorMessage = null) }
                try {
                    val result = if (tagId == null) {
                        tagRepository.add(request)
                    } else {
                        tagRepository.update(tagId, request)
                    }
                    result.onRight { savedTag ->
                        val toastRes = if (tagId == null) {
                            Res.string.tag_editor_created_toast
                        } else {
                            Res.string.tag_editor_updated_toast
                        }
                        eventHandler.sendEvent(UIEvent.Toast(UiText.Resource(toastRes)))
                        router.popWithResult(TagSavedResult(savedTag.id))
                    }
                    result
                } finally {
                    _uiState.update { it.copy(isSaving = false) }
                }
            }
        }
    }

    fun onDeleteClick() {
        val id = tagId ?: return
        if (_uiState.value.isSaving) return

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
                launchSafe(
                    loadingMode = LoadingMode.None,
                    handler = { uiError ->
                        _uiState.update { it.copy(errorMessage = uiError.message) }
                        true
                    }
                ) {
                    _uiState.update { it.copy(isSaving = true, errorMessage = null) }
                    try {
                        tagRepository.remove(id).onRight {
                            eventHandler.sendEvent(
                                UIEvent.Toast(UiText.Resource(Res.string.tag_editor_deleted_toast))
                            )
                            router.pop()
                        }
                    } finally {
                        _uiState.update { it.copy(isSaving = false) }
                    }
                }
            }
        }
    }

    fun onDismiss() {
        if (!_uiState.value.isSaving) {
            router.pop()
        }
    }
}
