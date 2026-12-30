package com.denchic45.template.core.di

import com.denchic45.template.core.presentation.MainViewModel
import com.denchic45.template.core.ui.overlay.OverlayImagesViewModel
import com.denchic45.template.features.auth.AuthViewModel
import com.denchic45.template.features.auth.RegisterViewModel
import com.denchic45.template.features.home.HomeViewModel
import com.denchic45.template.features.noteeditor.NoteEditorViewModel
import com.denchic45.template.features.projects.ContextPickerViewModel
import com.denchic45.template.features.projects.ProjectEditorViewModel
import com.denchic45.template.features.projects.ProjectPickerViewModel
import com.denchic45.template.features.settings.SettingsViewModel
import com.denchic45.template.features.tags.TagEditorViewModel
import com.denchic45.template.features.tags.TagPickerViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val viewModelModule = module {
    viewModelOf(::MainViewModel)
    viewModelOf(::AuthViewModel)
    viewModelOf(::RegisterViewModel)
    viewModel {
        NoteEditorViewModel(
            noteId = it.getOrNull(),
            router = get(),
            eventHandler = get(),
            errorHandler = get(),
            loadingHandler = get(),
            noteRepository = get(),
            noteAttachmentRepository = get(),
            projectRepository = get(),
            tagRepository = get(),
            notificationPermissionManager = get(),
            permissionManager = get(),
            cameraCaptureManager = get(),
            audioRecorder = get(),
            audioPlayer = get()
        )
    }
    viewModelOf(::HomeViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::ContextPickerViewModel)
    viewModel {
        ProjectEditorViewModel(
            projectId = it.getOrNull(),
            router = get(),
            eventHandler = get(),
            errorHandler = get(),
            projectRepository = get()
        )
    }
    viewModel {
        ProjectPickerViewModel(
            initialProjectId = it.getOrNull(),
            router = get(),
            projectRepository = get()
        )
    }
    viewModel {
        TagEditorViewModel(
            tagId = it.getOrNull(),
            router = get(),
            eventHandler = get(),
            errorHandler = get(),
            tagRepository = get()
        )
    }
    viewModel {
        TagPickerViewModel(
            initialTagIds = it.get(),
            router = get(),
            eventHandler = get(),
            errorHandler = get(),
            tagRepository = get()
        )
    }
    viewModelOf(::OverlayImagesViewModel)
}