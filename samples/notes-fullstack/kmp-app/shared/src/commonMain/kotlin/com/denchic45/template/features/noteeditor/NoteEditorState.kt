package com.denchic45.template.features.noteeditor

import androidx.compose.ui.text.input.TextFieldValue
import com.denchic45.template.api.note.model.NoteColor
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.project.model.ProjectResponse
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.api.tag.model.TagResponse
import com.denchic45.template.core.audio.AudioPlaybackState
import com.denchic45.template.data.model.NoteAttachment
import kotlinx.datetime.LocalDateTime

data class NoteEditorUiState(
    val draft: NoteEditorDraft = NoteEditorDraft(),
    val selectedProject: ProjectResponse? = null,
    val selectedTags: List<TagResponse> = emptyList(),
    val attachments: List<NoteAttachment> = emptyList(),
    val isCameraAvailable: Boolean = false,
    val isCameraPermissionSettingsDialogVisible: Boolean = false,
    val isAudioRecordingAvailable: Boolean = false,
    val isRecordingAudio: Boolean = false,
    val recordingElapsedMs: Long = 0L,
    val playbackState: AudioPlaybackState = AudioPlaybackState(),
    val downloadingAudioId: String? = null,
    val isAudioPermissionSettingsDialogVisible: Boolean = false,
    val pendingDeleteAttachment: NoteAttachment? = null,
    val isNewNote: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val isLoading: Boolean = false,
    val isReminderDialogVisible: Boolean = false,
    val isMoreSheetVisible: Boolean = false,
    val isAttachmentSheetVisible: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false
)

data class NoteEditorDraft(
    val title: TextFieldValue = TextFieldValue(""),
    val content: TextFieldValue = TextFieldValue(""),
    val projectId: ProjectId? = null,
    val tagIds: List<TagId> = emptyList(),
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isDeleted: Boolean = false,
    val reminder: LocalDateTime? = null,
    val color: NoteColor? = null
)
