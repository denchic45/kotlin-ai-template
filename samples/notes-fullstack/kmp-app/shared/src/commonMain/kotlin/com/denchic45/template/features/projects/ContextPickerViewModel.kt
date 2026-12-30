package com.denchic45.template.features.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.denchic45.template.api.error.ProjectNotFound
import com.denchic45.template.api.note.model.NoteContext
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.core.presentation.error.ApiFailure
import com.denchic45.template.core.presentation.handlers.ErrorHandler
import com.denchic45.template.core.presentation.handlers.EventHandler
import com.denchic45.template.core.presentation.handlers.UIEvent
import com.denchic45.template.core.presentation.model.UiText
import com.denchic45.template.core.resource.stateInCacheableResource
import com.denchic45.template.core.ui.navigation.Confirmation
import com.denchic45.template.core.ui.navigation.ProjectEditor
import com.denchic45.template.core.ui.navigation.router.Confirmed
import com.denchic45.template.core.ui.navigation.router.ContextSelectedResult
import com.denchic45.template.core.ui.navigation.router.Router
import com.denchic45.template.core.ui.navigation.router.push
import com.denchic45.template.data.repository.ProjectRepository
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_cancel
import com.denchic45.template.resources.project_deleted_success
import com.denchic45.template.resources.project_editor_action_delete
import com.denchic45.template.resources.project_editor_delete_dialog_text
import com.denchic45.template.resources.project_editor_delete_dialog_title
import com.denchic45.template.resources.project_error_not_found
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ProjectsUiState(
    val selectedContext: NoteContext,
    val inboxCount: Int = 0,
    val allCount: Int = 0,
    val trashCount: Int = 0,
    val projectCounts: Map<ProjectId, Int> = emptyMap(),
    val isProjectsExpanded: Boolean = true
)

class ContextPickerViewModel(
    val initialContext: NoteContext,
    private val router: Router,
    private val eventHandler: EventHandler,
    private val errorHandler: ErrorHandler,
    private val projectRepository: ProjectRepository
) : ViewModel(), ErrorHandler by errorHandler {

    private val _selectedContext = MutableStateFlow(initialContext)

    val projects = projectRepository.observeAll().stateInCacheableResource(viewModelScope)

    val state: StateFlow<ProjectsUiState> = combine(
        _selectedContext,
        projectRepository.countInbox(),
        projectRepository.countAll(),
        projectRepository.countTrash(),
        projectRepository.countByProjects()
    ) { selectedContext, inbox, all, trash, projectCounts ->
        ProjectsUiState(
            selectedContext = selectedContext,
            inboxCount = inbox,
            allCount = all,
            trashCount = trash,
            projectCounts = projectCounts
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProjectsUiState(selectedContext = initialContext)
    )

    fun onContextClick(context: NoteContext) {
        router.popWithResult(ContextSelectedResult(context))
    }

    fun onAddProjectClick() {
        router.push(ProjectEditor(projectId = null))
    }

    fun onEditProjectClick(projectId: ProjectId) {
        router.push(ProjectEditor(projectId = projectId))
    }

    fun onRemoveProjectClick(projectId: ProjectId) {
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
                    handler = { uiError ->
                        val failure = uiError.origin
                        if (failure is ApiFailure && failure.error is ProjectNotFound) {
                            eventHandler.sendEvent(UIEvent.Toast(UiText.Resource(Res.string.project_error_not_found)))
                            true
                        } else false
                    }
                ) {
                    projectRepository.remove(projectId).onRight {
                        if ((_selectedContext.value as? NoteContext.Project)?.id == projectId) {
                            _selectedContext.value = NoteContext.All
                        }
                        eventHandler.sendEvent(UIEvent.Toast(UiText.Resource(Res.string.project_deleted_success)))
                    }
                }
            }
        }
    }
}
