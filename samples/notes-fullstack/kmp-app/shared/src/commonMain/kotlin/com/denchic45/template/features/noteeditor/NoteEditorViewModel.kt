package com.denchic45.template.features.noteeditor

import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.denchic45.template.api.attachment.model.AttachmentType
import com.denchic45.template.api.note.model.NoteColor
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.note.model.NoteResponse
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.core.audio.AudioPlaybackState
import com.denchic45.template.core.audio.AudioPlayer
import com.denchic45.template.core.audio.AudioRecorder
import com.denchic45.template.core.camera.CameraCaptureManager
import com.denchic45.template.core.notifications.NotificationPermissionManager
import com.denchic45.template.core.permissions.AppPermission
import com.denchic45.template.core.permissions.PermissionManager
import com.denchic45.template.core.permissions.PermissionStatus
import com.denchic45.template.core.presentation.error.toUiError
import com.denchic45.template.core.presentation.handlers.ErrorHandler
import com.denchic45.template.core.presentation.handlers.EventHandler
import com.denchic45.template.core.presentation.handlers.LoadingHandler
import com.denchic45.template.core.presentation.handlers.LoadingMode
import com.denchic45.template.core.presentation.handlers.UIEvent
import com.denchic45.template.core.presentation.model.UiText
import com.denchic45.template.core.resource.getValueOrNull
import com.denchic45.template.core.resource.stateInCacheableResource
import com.denchic45.template.core.ui.navigation.Confirmation
import com.denchic45.template.core.ui.navigation.OverlayImages
import com.denchic45.template.core.ui.navigation.ProjectPicker
import com.denchic45.template.core.ui.navigation.TagPicker
import com.denchic45.template.core.ui.navigation.router.Confirmed
import com.denchic45.template.core.ui.navigation.router.ProjectSelectedResult
import com.denchic45.template.core.ui.navigation.router.Router
import com.denchic45.template.core.ui.navigation.router.TagsSelectedResult
import com.denchic45.template.core.ui.navigation.router.pop
import com.denchic45.template.core.ui.navigation.router.push
import com.denchic45.template.core.util.createLogger
import com.denchic45.template.data.mapper.toDraft
import com.denchic45.template.data.model.CreateNote
import com.denchic45.template.data.model.NoteAttachment
import com.denchic45.template.data.model.UpdateNote
import com.denchic45.template.data.repository.NoteAttachmentRepository
import com.denchic45.template.data.repository.NoteRepository
import com.denchic45.template.data.repository.ProjectRepository
import com.denchic45.template.data.repository.TagRepository
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_cancel
import com.denchic45.template.resources.note_action_delete
import com.denchic45.template.resources.note_action_delete_forever
import com.denchic45.template.resources.note_archived_toast
import com.denchic45.template.resources.note_attachment_capture_failed_toast
import com.denchic45.template.resources.note_audio_playback_failed_toast
import com.denchic45.template.resources.note_audio_record_failed_toast
import com.denchic45.template.resources.note_delete_dialog_confirm
import com.denchic45.template.resources.note_delete_dialog_text
import com.denchic45.template.resources.note_delete_dialog_title
import com.denchic45.template.resources.note_delete_forever_dialog_text
import com.denchic45.template.resources.note_delete_forever_dialog_title
import com.denchic45.template.resources.note_deleted_forever_toast
import com.denchic45.template.resources.note_editor_saved_toast
import com.denchic45.template.resources.note_restored_toast
import com.denchic45.template.resources.note_unarchived_toast
import com.denchic45.template.resources.permission_audio_denied_toast
import com.denchic45.template.resources.permission_camera_denied_toast
import com.denchic45.template.resources.settings_notifications_permission_denied
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.getString

class NoteEditorViewModel(
    private val noteId: NoteId?,
    private val router: Router,
    private val eventHandler: EventHandler,
    private val errorHandler: ErrorHandler,
    private val loadingHandler: LoadingHandler,
    private val noteRepository: NoteRepository,
    private val noteAttachmentRepository: NoteAttachmentRepository,
    projectRepository: ProjectRepository,
    tagRepository: TagRepository,
    private val notificationPermissionManager: NotificationPermissionManager,
    private val permissionManager: PermissionManager,
    private val cameraCaptureManager: CameraCaptureManager,
    private val audioRecorder: AudioRecorder,
    private val audioPlayer: AudioPlayer
) : ViewModel(), ErrorHandler by errorHandler, LoadingHandler by loadingHandler {
    private val logger = createLogger()
    private val _originalNote = MutableStateFlow<NoteResponse?>(null)
    private val _draft = MutableStateFlow(NoteEditorDraft())
    private val _pendingAttachments = MutableStateFlow<List<NoteAttachment>>(emptyList())
    private val _isLoading = MutableStateFlow(noteId != null)
    private val _isReminderDialogVisible = MutableStateFlow(false)
    private val _isMoreSheetVisible = MutableStateFlow(false)
    private val _isAttachmentSheetVisible = MutableStateFlow(false)
    private val _isCameraPermissionSettingsDialogVisible = MutableStateFlow(false)
    private val _isAudioPermissionSettingsDialogVisible = MutableStateFlow(false)
    private val _pendingDeleteAttachment = MutableStateFlow<NoteAttachment?>(null)
    private val _downloadingAudioId = MutableStateFlow<String?>(null)
    private var isSaved = false

    private val _projects = projectRepository.observeAll()
        .stateInCacheableResource(viewModelScope, started = SharingStarted.WhileSubscribed(5000))
    private val _tags = tagRepository.findAll()
        .stateInCacheableResource(viewModelScope, started = SharingStarted.WhileSubscribed(5000))
    private val _attachments = if (noteId != null) {
        noteAttachmentRepository.observeByNoteId(noteId)
    } else {
        _pendingAttachments
    }

    private val historyManager = NoteHistoryManager(viewModelScope)

    private fun hasChanges(): Boolean {
        val original = _originalNote.value
        val draft = _draft.value
        return if (original == null) {
            if (noteId != null) false
            else draft.title.text.isNotBlank() ||
                draft.content.text.isNotBlank() ||
                _pendingAttachments.value.isNotEmpty()
        } else {
            draft.title.text != original.title ||
                draft.content.text != original.content ||
                draft.projectId != original.projectId ||
                draft.tagIds != original.tagIds ||
                draft.isPinned != original.isPinned ||
                draft.isArchived != original.isArchived ||
                draft.isDeleted != original.isDeleted ||
                draft.reminder != original.reminder ||
                draft.color != original.color
        }
    }

    private data class SheetFlags(
        val isReminderDialogVisible: Boolean,
        val isMoreSheetVisible: Boolean,
        val isAttachmentSheetVisible: Boolean,
        val isCameraPermissionSettingsDialogVisible: Boolean,
        val isAudioPermissionSettingsDialogVisible: Boolean,
        val pendingDeleteAttachment: NoteAttachment?
    )

    private data class AudioUiSnapshot(
        val isRecording: Boolean,
        val elapsedMs: Long,
        val playbackState: AudioPlaybackState,
        val downloadingAudioId: String?
    )

    private val _audioSnapshot = combine(
        audioRecorder.isRecording,
        audioRecorder.elapsedMs,
        audioPlayer.state,
        _downloadingAudioId,
        ::AudioUiSnapshot
    )

    val uiState: StateFlow<NoteEditorUiState> = combine(
        combine(_isLoading, _attachments, _audioSnapshot, ::Triple),
        _draft,
        combine(_projects, _tags, ::Pair),
        combine(
            combine(_isReminderDialogVisible, _isMoreSheetVisible, _isAttachmentSheetVisible, ::Triple),
            combine(_isCameraPermissionSettingsDialogVisible, _isAudioPermissionSettingsDialogVisible, _pendingDeleteAttachment, ::Triple)
        ) { (reminder, more, attachment), (cameraPerm, audioPerm, pendingDelete) ->
            SheetFlags(
                isReminderDialogVisible = reminder,
                isMoreSheetVisible = more,
                isAttachmentSheetVisible = attachment,
                isCameraPermissionSettingsDialogVisible = cameraPerm,
                isAudioPermissionSettingsDialogVisible = audioPerm,
                pendingDeleteAttachment = pendingDelete
            )
        },
        combine(historyManager.canUndo, historyManager.canRedo, ::Pair)
    ) { (isLoading, attachments, audio), draft, (projectsResource, tagsResource), flags, (canUndo, canRedo) ->
        val selectedProject = draft.projectId?.let { id ->
            projectsResource.getValueOrNull()?.firstOrNull { it.id == id }
        }
        val tagsById = tagsResource.getValueOrNull()?.associateBy { it.id }.orEmpty()
        val selectedTags = draft.tagIds.mapNotNull { tagsById[it] }

        NoteEditorUiState(
            draft = draft,
            selectedProject = selectedProject,
            selectedTags = selectedTags,
            attachments = attachments,
            isCameraAvailable = cameraCaptureManager.isAvailable,
            isCameraPermissionSettingsDialogVisible = flags.isCameraPermissionSettingsDialogVisible,
            isAudioRecordingAvailable = audioRecorder.isAvailable,
            isRecordingAudio = audio.isRecording,
            recordingElapsedMs = audio.elapsedMs,
            playbackState = audio.playbackState,
            downloadingAudioId = audio.downloadingAudioId,
            isAudioPermissionSettingsDialogVisible = flags.isAudioPermissionSettingsDialogVisible,
            pendingDeleteAttachment = flags.pendingDeleteAttachment,
            isNewNote = noteId == null,
            hasUnsavedChanges = hasChanges(),
            isLoading = isLoading,
            isReminderDialogVisible = flags.isReminderDialogVisible,
            isMoreSheetVisible = flags.isMoreSheetVisible,
            isAttachmentSheetVisible = flags.isAttachmentSheetVisible,
            canUndo = canUndo,
            canRedo = canRedo
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NoteEditorUiState(
            isLoading = noteId != null,
            isCameraAvailable = cameraCaptureManager.isAvailable,
            isAudioRecordingAvailable = audioRecorder.isAvailable
        )
    )

    init {
        if (noteId != null) {
            loadNote(noteId)
            viewModelScope.launch {
                noteAttachmentRepository.refreshForNote(noteId)
            }
        }
    }

    private fun loadNote(id: NoteId) {
        noteRepository.observeById(id)
            .onEach { result ->
                result.getOrNull()?.let { note ->
                    val isFirstLoad = _originalNote.value == null
                    val shouldUpdateDraft = isFirstLoad || !hasChanges()
                    _originalNote.value = note
                    if (shouldUpdateDraft) {
                        val loadedDraft = note.toDraft()
                        _draft.value = loadedDraft
                        if (isFirstLoad) {
                            historyManager.reset(loadedDraft.title, loadedDraft.content)
                        }
                    }
                }

                _isLoading.value = false

                result.leftOrNull()?.let { failure ->
                    logger.w { "Failed to refresh note $id: $failure" }
                    if (_originalNote.value == null) {
                        eventHandler.handleUiError(
                            uiError = failure.toUiError(),
                            onRetry = { loadNote(id) }
                        )
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun onTitleChange(newValue: TextFieldValue) {
        isSaved = false
        _draft.update { it.copy(title = newValue) }
        historyManager.recordChange(newValue, _draft.value.content)
    }

    fun onContentChange(newValue: TextFieldValue) {
        isSaved = false
        _draft.update { it.copy(content = newValue) }
        historyManager.recordChange(_draft.value.title, newValue)
    }

    fun onProjectSelect(projectId: ProjectId?) {
        isSaved = false
        _draft.update { it.copy(projectId = projectId) }
    }

    fun onTagsSelect(tagIds: List<TagId>) {
        isSaved = false
        _draft.update { it.copy(tagIds = tagIds) }
    }

    fun onProjectClick() {
        _isMoreSheetVisible.value = false
        viewModelScope.launch {
            val destination = ProjectPicker(selectedProjectId = _draft.value.projectId)
            router.push(destination)
            val result = router.receiveResult<ProjectSelectedResult>(from = destination)
            if (result != null) {
                onProjectSelect(result.projectId)
            }
        }
    }

    fun onTagsClick() {
        _isMoreSheetVisible.value = false
        viewModelScope.launch {
            val destination = TagPicker(selectedTagIds = _draft.value.tagIds.toSet())
            router.push(destination)
            val result = router.receiveResult<TagsSelectedResult>(from = destination)
            if (result != null) {
                onTagsSelect(result.tagIds.toList())
            }
        }
    }

    fun onTogglePin() {
        isSaved = false
        _draft.update { it.copy(isPinned = !it.isPinned) }
    }

    fun onColorSelect(color: NoteColor?) {
        isSaved = false
        _draft.update { it.copy(color = color) }
    }

    fun onToggleArchive() {
        _isMoreSheetVisible.value = false
        val currentDraft = _draft.value
        val newArchived = !currentDraft.isArchived
        val toastRes = if (newArchived) {
            Res.string.note_archived_toast
        } else {
            Res.string.note_unarchived_toast
        }

        _draft.update { it.copy(isArchived = newArchived) }

        val id = noteId
        if (id == null) {
            isSaved = false
            viewModelScope.launch {
                eventHandler.sendEvent(UIEvent.Toast(UiText.Resource(toastRes)))
            }
            return
        }

        launchSafe(loadingMode = LoadingMode.None) {
            noteRepository.setArchived(id, newArchived)
                .onRight { updatedNote ->
                    _originalNote.value = updatedNote
                    isSaved = true
                    eventHandler.sendEvent(UIEvent.Toast(UiText.Resource(toastRes)))
                }
                .onLeft {
                    _draft.update { it.copy(isArchived = !newArchived) }
                }
        }
    }

    fun onToggleReminder() {
        _isReminderDialogVisible.value = true
    }

    fun onReminderSelect(reminder: LocalDateTime) {
        isSaved = false
        _draft.update { it.copy(reminder = reminder) }
        _isReminderDialogVisible.value = false

        if (!notificationPermissionManager.hasPermission()) {
            viewModelScope.launch {
                val granted = notificationPermissionManager.requestPermission()
                if (!granted) {
                    eventHandler.sendEvent(
                        UIEvent.Toast(UiText.Resource(Res.string.settings_notifications_permission_denied))
                    )
                }
            }
        }
    }

    fun onReminderRemove() {
        isSaved = false
        _draft.update { it.copy(reminder = null) }
        _isReminderDialogVisible.value = false
    }

    fun onDismissReminderDialog() {
        _isReminderDialogVisible.value = false
    }

    fun onMoreClick() {
        _isMoreSheetVisible.value = true
    }

    fun onDismissMoreSheet() {
        _isMoreSheetVisible.value = false
    }

    fun onAddAttachmentClick() {
        _isAttachmentSheetVisible.value = true
    }

    fun onDismissAttachmentSheet() {
        _isAttachmentSheetVisible.value = false
    }

    fun onTakePhotoClick() {
        _isAttachmentSheetVisible.value = false
        viewModelScope.launch {
            when (permissionManager.request(AppPermission.Camera)) {
                PermissionStatus.GRANTED -> {
                    val photo = cameraCaptureManager.takePhoto() ?: return@launch
                    runCatching {
                        noteAttachmentRepository.saveCapturedPhoto(
                            noteId = noteId,
                            tempPhotoPath = photo.path,
                            mimeType = photo.mimeType
                        )
                    }.onSuccess { savedAttachment ->
                        if (noteId == null) {
                            isSaved = false
                            _pendingAttachments.update { it + savedAttachment }
                        }
                    }.onFailure { error ->
                        logger.e(error) { "Failed to compress and save captured photo" }
                        eventHandler.sendEvent(
                            UIEvent.Toast(UiText.Resource(Res.string.note_attachment_capture_failed_toast))
                        )
                    }
                }
                PermissionStatus.DENIED -> {
                    eventHandler.sendEvent(
                        UIEvent.Toast(UiText.Resource(Res.string.permission_camera_denied_toast))
                    )
                }
                PermissionStatus.PERMANENTLY_DENIED -> {
                    _isCameraPermissionSettingsDialogVisible.value = true
                }
            }
        }
    }

    fun onImagesPicked(images: List<Pair<ByteArray, String>>) {
        if (images.isEmpty()) return
        viewModelScope.launch {
            var hadError = false
            images.forEach { (bytes, fileName) ->
                runCatching {
                    noteAttachmentRepository.savePhotoBytes(
                        noteId = noteId,
                        rawBytes = bytes,
                        fileName = fileName
                    )
                }.onSuccess { savedAttachment ->
                    if (noteId == null) {
                        isSaved = false
                        _pendingAttachments.update { it + savedAttachment }
                    }
                }.onFailure { error ->
                    hadError = true
                    logger.e(error) { "Failed to compress and save picked photo $fileName" }
                }
            }
            if (hadError) {
                eventHandler.sendEvent(
                    UIEvent.Toast(UiText.Resource(Res.string.note_attachment_capture_failed_toast))
                )
            }
        }
    }

    fun onOpenCameraSettingsConfirm() {
        _isCameraPermissionSettingsDialogVisible.value = false
        permissionManager.openAppSettings()
    }

    fun onDismissCameraSettingsDialog() {
        _isCameraPermissionSettingsDialogVisible.value = false
    }

    fun onAttachmentClick(index: Int) {
        val urls = uiState.value.attachments
            .filter { it.type == AttachmentType.IMAGE }
            .mapNotNull { it.displayUri }
        if (urls.isEmpty()) return
        router.push(OverlayImages(urls = urls, initialIndex = index.coerceIn(0, urls.lastIndex)))
    }

    fun onRemoveAttachment(attachment: NoteAttachment) {
        _pendingDeleteAttachment.value = attachment
    }

    fun onConfirmRemoveAttachment() {
        val attachment = _pendingDeleteAttachment.value ?: return
        _pendingDeleteAttachment.value = null
        if (audioPlayer.state.value.playingId == attachment.id.value.toString()) {
            audioPlayer.stop()
        }
        viewModelScope.launch {
            if (noteId == null) {
                _pendingAttachments.update { list -> list.filterNot { it.id == attachment.id } }
            }
            noteAttachmentRepository.deleteAttachment(attachment)
        }
    }

    fun onDismissRemoveAttachmentDialog() {
        _pendingDeleteAttachment.value = null
    }

    fun onRetryAttachment(attachment: NoteAttachment) {
        viewModelScope.launch {
            noteAttachmentRepository.retryAttachment(attachment)
        }
    }

    fun onAddImageClick() {
        _isAttachmentSheetVisible.value = false
        // TODO: Integrate image picker (FileKit)
    }

    fun onRecordAudioClick() {
        _isAttachmentSheetVisible.value = false
        viewModelScope.launch {
            when (permissionManager.request(AppPermission.RecordAudio)) {
                PermissionStatus.GRANTED -> {
                    audioPlayer.stop()
                    val started = audioRecorder.start()
                    if (!started) {
                        eventHandler.sendEvent(
                            UIEvent.Toast(UiText.Resource(Res.string.note_audio_record_failed_toast))
                        )
                    }
                }
                PermissionStatus.DENIED -> {
                    eventHandler.sendEvent(
                        UIEvent.Toast(UiText.Resource(Res.string.permission_audio_denied_toast))
                    )
                }
                PermissionStatus.PERMANENTLY_DENIED -> {
                    _isAudioPermissionSettingsDialogVisible.value = true
                }
            }
        }
    }

    fun onStopAudioRecordingClick() {
        viewModelScope.launch {
            val recorded = audioRecorder.stop() ?: return@launch
            runCatching {
                noteAttachmentRepository.saveRecordedAudio(
                    noteId = noteId,
                    tempAudioPath = recorded.path,
                    durationMs = recorded.durationMs,
                    mimeType = recorded.mimeType
                )
            }.onSuccess { savedAttachment ->
                if (noteId == null) {
                    isSaved = false
                    _pendingAttachments.update { it + savedAttachment }
                }
            }.onFailure { error ->
                logger.e(error) { "Failed to save recorded audio" }
                eventHandler.sendEvent(
                    UIEvent.Toast(UiText.Resource(Res.string.note_audio_record_failed_toast))
                )
            }
        }
    }

    fun onCancelAudioRecordingClick() {
        viewModelScope.launch {
            audioRecorder.cancel()
        }
    }

    fun onAudioFilePicked(bytes: ByteArray, fileName: String) {
        val ext = fileName.substringAfterLast('.', missingDelimiterValue = "m4a").lowercase()
        val mimeType = when (ext) {
            "mp3" -> "audio/mpeg"
            "ogg" -> "audio/ogg"
            "wav" -> "audio/wav"
            else -> "audio/mp4"
        }
        viewModelScope.launch {
            runCatching {
                noteAttachmentRepository.savePickedAudio(
                    noteId = noteId,
                    bytes = bytes,
                    fileName = fileName,
                    mimeType = mimeType
                )
            }.onSuccess { savedAttachment ->
                if (noteId == null) {
                    isSaved = false
                    _pendingAttachments.update { it + savedAttachment }
                }
            }.onFailure { error ->
                logger.e(error) { "Failed to save picked audio" }
                eventHandler.sendEvent(
                    UIEvent.Toast(UiText.Resource(Res.string.note_audio_record_failed_toast))
                )
            }
        }
    }

    fun onTogglePlayAudio(attachment: NoteAttachment) {
        val idKey = attachment.id.value.toString()
        val currentState = audioPlayer.state.value
        if (currentState.playingId == idKey && currentState.isPlaying) {
            audioPlayer.pause()
            return
        }

        viewModelScope.launch {
            val localPath = if (attachment.localPath != null) {
                noteAttachmentRepository.ensureLocalFile(attachment)
            } else {
                _downloadingAudioId.value = idKey
                try {
                    noteAttachmentRepository.ensureLocalFile(attachment)
                } finally {
                    _downloadingAudioId.value = null
                }
            }

            if (localPath == null) {
                eventHandler.sendEvent(
                    UIEvent.Toast(UiText.Resource(Res.string.note_audio_playback_failed_toast))
                )
                return@launch
            }

            val played = audioPlayer.play(idKey, localPath)
            if (!played) {
                eventHandler.sendEvent(
                    UIEvent.Toast(UiText.Resource(Res.string.note_audio_playback_failed_toast))
                )
            }
        }
    }

    fun onSeekAudio(positionMs: Long) {
        audioPlayer.seekTo(positionMs)
    }

    fun onOpenAudioSettingsConfirm() {
        _isAudioPermissionSettingsDialogVisible.value = false
        permissionManager.openAppSettings()
    }

    fun onDismissAudioSettingsDialog() {
        _isAudioPermissionSettingsDialogVisible.value = false
    }

    fun onDeleteClick() {
        _isMoreSheetVisible.value = false
        val id = noteId ?: run {
            val pending = _pendingAttachments.value
            if (pending.isNotEmpty()) {
                viewModelScope.launch {
                    pending.forEach { noteAttachmentRepository.deleteAttachment(it) }
                }
                _pendingAttachments.value = emptyList()
            }
            isSaved = true
            router.pop()
            return
        }

        viewModelScope.launch {
            val confirmation = Confirmation(
                title = getString(Res.string.note_delete_dialog_title),
                text = getString(Res.string.note_delete_dialog_text),
                confirmText = getString(Res.string.note_delete_dialog_confirm),
                dismissText = getString(Res.string.common_action_cancel),
                isDestructive = true
            )
            router.push(confirmation)
            val result = router.receiveResult<Confirmed>(from = confirmation)
            if (result?.confirmed == true) {
                launchSafe(loadingMode = LoadingMode.Instant()) {
                    val removeResult = noteRepository.remove(id)
                    removeResult.onRight {
                        isSaved = true
                        eventHandler.sendEvent(UIEvent.Toast(UiText.Resource(Res.string.note_action_delete)))
                        router.pop()
                    }
                }
            }
        }
    }

    fun onRestoreClick() {
        _isMoreSheetVisible.value = false
        val id = noteId ?: return

        launchSafe(loadingMode = LoadingMode.None) {
            noteRepository.restore(id).onRight { restoredNote ->
                _originalNote.value = restoredNote
                _draft.update { it.copy(isDeleted = false) }
                isSaved = true
                eventHandler.sendEvent(UIEvent.Toast(UiText.Resource(Res.string.note_restored_toast)))
            }
        }
    }

    fun onDeleteForeverClick() {
        _isMoreSheetVisible.value = false
        val id = noteId ?: return

        viewModelScope.launch {
            val confirmation = Confirmation(
                title = getString(Res.string.note_delete_forever_dialog_title),
                text = getString(Res.string.note_delete_forever_dialog_text),
                confirmText = getString(Res.string.note_action_delete_forever),
                dismissText = getString(Res.string.common_action_cancel),
                isDestructive = true
            )
            router.push(confirmation)
            val result = router.receiveResult<Confirmed>(from = confirmation)
            if (result?.confirmed == true) {
                launchSafe(loadingMode = LoadingMode.Instant()) {
                    noteRepository.deleteForever(id).onRight {
                        isSaved = true
                        eventHandler.sendEvent(
                            UIEvent.Toast(UiText.Resource(Res.string.note_deleted_forever_toast))
                        )
                        router.pop()
                    }
                }
            }
        }
    }

    fun onUndo() {
        historyManager.undo(_draft.value.title, _draft.value.content)?.let { snapshot ->
            isSaved = false
            _draft.update { it.copy(title = snapshot.title, content = snapshot.content) }
        }
    }

    fun onRedo() {
        historyManager.redo(_draft.value.title, _draft.value.content)?.let { snapshot ->
            isSaved = false
            _draft.update { it.copy(title = snapshot.title, content = snapshot.content) }
        }
    }

    fun onFocusLost() {
        if (noteId != null && _originalNote.value == null) return
        historyManager.recordChange(_draft.value.title, _draft.value.content, force = true)
    }

    fun onDiscardChanges() {
        if (noteId == null) {
            val pending = _pendingAttachments.value
            if (pending.isNotEmpty()) {
                viewModelScope.launch {
                    pending.forEach { noteAttachmentRepository.deleteAttachment(it) }
                }
                _pendingAttachments.value = emptyList()
            }
        }
        _draft.value = _originalNote.value?.toDraft() ?: NoteEditorDraft()
        isSaved = true
    }

    fun onSaveClick(onSuccess: () -> Unit = {}) {
        if (!hasChanges()) return

        val draft = _draft.value

        launchSafe(loadingMode = LoadingMode.Delayed()) {
            val result = if (noteId == null) {
                val newNoteId = NoteId(Uuid.random())
                val pending = _pendingAttachments.value
                noteRepository.add(
                    CreateNote(
                        title = draft.title.text,
                        content = draft.content.text,
                        projectId = draft.projectId,
                        tagIds = draft.tagIds,
                        isPinned = draft.isPinned,
                        reminder = draft.reminder,
                        color = draft.color
                    ),
                    noteId = newNoteId,
                    attachments = pending
                ).onRight {
                    _pendingAttachments.value = emptyList()
                }
            } else {
                noteRepository.update(
                    noteId,
                    UpdateNote(
                        title = draft.title.text,
                        content = draft.content.text,
                        projectId = draft.projectId,
                        tagIds = draft.tagIds,
                        isPinned = draft.isPinned,
                        isArchived = draft.isArchived,
                        reminder = draft.reminder,
                        color = draft.color
                    )
                )
            }

            result.onRight { savedNote ->
                _originalNote.value = savedNote
                isSaved = true
                eventHandler.sendEvent(UIEvent.Toast(UiText.Resource(Res.string.note_editor_saved_toast)))
                onSuccess()
            }
        }
    }

    fun saveNoteIfNeeded() {
        if (isSaved) return
        if (!hasChanges()) return

        val draft = _draft.value
        isSaved = true
        logger.i { "Saving note on exit" }

        if (noteId == null) {
            val pending = _pendingAttachments.value
            if (draft.title.text.isNotBlank() || draft.content.text.isNotBlank() || pending.isNotEmpty()) {
                val newNoteId = NoteId(Uuid.random())
                logger.i { "add note async" }
                _pendingAttachments.value = emptyList()
                noteRepository.addAsync(
                    CreateNote(
                        title = draft.title.text,
                        content = draft.content.text,
                        projectId = draft.projectId,
                        tagIds = draft.tagIds,
                        isPinned = draft.isPinned,
                        reminder = draft.reminder,
                        color = draft.color
                    ),
                    noteId = newNoteId,
                    attachments = pending
                )
            }
        } else {
            logger.i { "update note async" }
            noteRepository.updateAsync(
                noteId,
                UpdateNote(
                    title = draft.title.text,
                    content = draft.content.text,
                    projectId = draft.projectId,
                    tagIds = draft.tagIds,
                    isPinned = draft.isPinned,
                    reminder = draft.reminder,
                    color = draft.color
                )
            )
        }
    }

    fun onBack() {
        saveNoteIfNeeded()
        router.pop()
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
        saveNoteIfNeeded()
    }
}
