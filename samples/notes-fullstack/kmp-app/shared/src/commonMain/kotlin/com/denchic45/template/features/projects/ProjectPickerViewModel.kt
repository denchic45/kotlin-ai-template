package com.denchic45.template.features.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.core.resource.stateInCacheableResource
import com.denchic45.template.core.ui.navigation.ProjectEditor
import com.denchic45.template.core.ui.navigation.router.ProjectSelectedResult
import com.denchic45.template.core.ui.navigation.router.Router
import com.denchic45.template.core.ui.navigation.router.pop
import com.denchic45.template.core.ui.navigation.router.push
import com.denchic45.template.data.repository.ProjectRepository

class ProjectPickerViewModel(
    val initialProjectId: ProjectId?,
    private val router: Router,
    projectRepository: ProjectRepository
) : ViewModel() {

    val projects = projectRepository.observeAll().stateInCacheableResource(viewModelScope)

    fun onProjectClick(projectId: ProjectId?) {
        router.popWithResult(ProjectSelectedResult(projectId))
    }

    fun onAddProjectClick() {
        router.push(ProjectEditor(projectId = null))
    }

    fun onBack() {
        router.pop()
    }
}
