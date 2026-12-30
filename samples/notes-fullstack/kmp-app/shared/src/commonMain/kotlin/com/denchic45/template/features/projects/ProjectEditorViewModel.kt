package com.denchic45.template.features.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.project.model.ProjectRequest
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
import com.denchic45.template.core.ui.navigation.router.ProjectSavedResult
import com.denchic45.template.core.ui.navigation.router.Router
import com.denchic45.template.core.ui.navigation.router.pop
import com.denchic45.template.core.ui.navigation.router.push
import com.denchic45.template.data.repository.ProjectRepository
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_cancel
import com.denchic45.template.resources.project_editor_action_delete
import com.denchic45.template.resources.project_editor_created_toast
import com.denchic45.template.resources.project_editor_delete_dialog_text
import com.denchic45.template.resources.project_editor_delete_dialog_title
import com.denchic45.template.resources.project_editor_deleted_toast
import com.denchic45.template.resources.project_editor_name_error_empty
import com.denchic45.template.resources.project_editor_updated_toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

data class ProjectEditorUiState(
    val name: String = "",
    val description: String = "",
    val nameError: UiText? = null,
    val errorMessage: UiText? = null,
    val isEditMode: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false
)

class ProjectEditorViewModel(
    private val projectId: ProjectId?,
    private val router: Router,
    private val eventHandler: EventHandler,
    private val errorHandler: ErrorHandler,
    private val projectRepository: ProjectRepository
) : ViewModel(), ErrorHandler by errorHandler {

    private val _uiState = MutableStateFlow(
        ProjectEditorUiState(
            isEditMode = projectId != null,
            isLoading = projectId != null
        )
    )
    val uiState: StateFlow<ProjectEditorUiState> = _uiState.asStateFlow()

    private var isInitialized = projectId == null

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
                        it.copy(nameError = UiText.Resource(Res.string.project_editor_name_error_empty))
                    }
                }
            }
        }
    }

    init {
        if (projectId != null) {
            loadProject(projectId)
        }
    }

    private fun loadProject(id: ProjectId) {
        projectRepository.observeById(id)
            .onEach { result ->
                result.getOrNull()?.let { project ->
                    if (!isInitialized) {
                        isInitialized = true
                        _uiState.update {
                            it.copy(
                                name = project.name,
                                description = project.description,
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

    fun onDescriptionChange(description: String) {
        _uiState.update { it.copy(description = description, errorMessage = null) }
    }

    fun onSaveClick() {
        if (_uiState.value.isSaving || _uiState.value.isLoading) return

        formValidator.onValid {
            val request = ProjectRequest(
                name = _uiState.value.name.trim(),
                description = _uiState.value.description.trim()
            )
            launchSafe(
                loadingMode = LoadingMode.None,
                handler = { uiError ->
                    _uiState.update { it.copy(errorMessage = uiError.message) }
                    true
                }
            ) {
                _uiState.update { it.copy(isSaving = true, errorMessage = null) }
                try {
                    val result = if (projectId == null) {
                        projectRepository.add(request)
                    } else {
                        projectRepository.update(projectId, request)
                    }
                    result.onRight { savedProject ->
                        val toastRes = if (projectId == null) {
                            Res.string.project_editor_created_toast
                        } else {
                            Res.string.project_editor_updated_toast
                        }
                        eventHandler.sendEvent(UIEvent.Toast(UiText.Resource(toastRes)))
                        router.popWithResult(ProjectSavedResult(savedProject.id))
                    }
                    result
                } finally {
                    _uiState.update { it.copy(isSaving = false) }
                }
            }
        }
    }

    fun onDeleteClick() {
        val id = projectId ?: return
        if (_uiState.value.isSaving) return

        viewModelScope.launch {
            val confirmation = Confirmation(
                title = getString(Res.string.project_editor_delete_dialog_title),
                text = getString(Res.string.project_editor_delete_dialog_text),
                confirmText = getString(Res.string.project_editor_action_delete),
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
                        projectRepository.remove(id).onRight {
                            eventHandler.sendEvent(
                                UIEvent.Toast(UiText.Resource(Res.string.project_editor_deleted_toast))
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
