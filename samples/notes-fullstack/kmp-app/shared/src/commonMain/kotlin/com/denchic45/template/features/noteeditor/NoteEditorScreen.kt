package com.denchic45.template.features.noteeditor

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.denchic45.template.api.attachment.model.AttachmentType
import com.denchic45.template.api.note.model.NoteColor
import com.denchic45.template.core.theme.noteColorOptions
import com.denchic45.template.core.theme.toBackgroundColor
import com.denchic45.template.data.sync.SyncStatus
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.core.presentation.handlers.BackHandler
import com.denchic45.template.core.ui.dialog.ConfirmDialog
import com.denchic45.template.core.ui.dialog.ReminderPickerDialog
import com.denchic45.template.core.util.formatDateTimeCompose
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_add
import com.denchic45.template.resources.common_action_back
import com.denchic45.template.resources.common_action_more
import com.denchic45.template.resources.ic_add
import com.denchic45.template.resources.ic_arrow_back
import com.denchic45.template.resources.note_editor_action_formatting
import com.denchic45.template.resources.note_editor_action_redo
import com.denchic45.template.resources.note_editor_action_styles
import com.denchic45.template.resources.note_editor_action_undo
import com.denchic45.template.resources.note_editor_content_placeholder
import com.denchic45.template.resources.note_editor_title_placeholder
import com.denchic45.template.resources.ic_close
import com.denchic45.template.resources.ic_color_lens
import com.denchic45.template.resources.ic_folder
import com.denchic45.template.resources.ic_format_bold
import com.denchic45.template.resources.ic_format_clear
import com.denchic45.template.resources.ic_format_h1
import com.denchic45.template.resources.ic_format_italic
import com.denchic45.template.resources.ic_format_strikethrough
import com.denchic45.template.resources.ic_format_underlined
import com.denchic45.template.resources.ic_match_case
import com.denchic45.template.resources.ic_more
import com.denchic45.template.resources.ic_keep
import com.denchic45.template.resources.ic_keep_filled
import com.denchic45.template.resources.ic_label
import com.denchic45.template.resources.note_action_pin
import com.denchic45.template.resources.note_action_unpin
import com.denchic45.template.resources.note_attachment_remove
import com.denchic45.template.resources.permission_action_open_settings
import com.denchic45.template.resources.permission_camera_required_msg
import com.denchic45.template.resources.permission_camera_required_title
import com.denchic45.template.resources.common_action_cancel
import com.denchic45.template.resources.common_action_close
import org.jetbrains.compose.resources.stringResource
import com.denchic45.template.resources.ic_add_alert
import com.denchic45.template.resources.ic_notifications_filled
import com.denchic45.template.resources.ic_redo
import com.denchic45.template.resources.note_action_add_reminder
import com.denchic45.template.resources.note_action_edit_reminder
import com.denchic45.template.resources.ic_style
import com.denchic45.template.resources.ic_text_format
import com.denchic45.template.resources.ic_undo
import com.denchic45.template.resources.ic_warning
import com.denchic45.template.resources.ic_pause
import com.denchic45.template.resources.ic_play_arrow
import com.denchic45.template.resources.ic_stop
import com.denchic45.template.resources.note_attachment_delete_audio_title
import com.denchic45.template.resources.note_attachment_delete_confirm
import com.denchic45.template.resources.note_attachment_delete_dialog_text
import com.denchic45.template.resources.note_attachment_delete_photo_title
import com.denchic45.template.resources.note_attachment_retry
import com.denchic45.template.resources.note_audio_cancel_recording
import com.denchic45.template.resources.note_audio_pause
import com.denchic45.template.resources.note_audio_play
import com.denchic45.template.resources.note_audio_recording
import com.denchic45.template.resources.note_audio_stop_and_save
import com.denchic45.template.resources.permission_audio_required_msg
import com.denchic45.template.resources.permission_audio_required_title
import com.denchic45.template.core.audio.AudioPlaybackState
import com.denchic45.template.data.model.NoteAttachment
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    noteId: NoteId?,
    viewModel: NoteEditorViewModel = koinViewModel<NoteEditorViewModel>(
        parameters = { parametersOf(noteId) }
    )
) {
    val uiState by viewModel.uiState.collectAsState()
    val draft = uiState.draft
    val coroutineScope = rememberCoroutineScope()

    val imagePickerLauncher = rememberFilePickerLauncher(
        type = FileKitType.Image,
        mode = FileKitMode.Multiple()
    ) { files ->
        if (files.isNullOrEmpty()) return@rememberFilePickerLauncher
        coroutineScope.launch {
            val picked = files.mapNotNull { file ->
                runCatching { file.readBytes() to file.name }.getOrNull()
            }
            if (picked.isNotEmpty()) {
                viewModel.onImagesPicked(picked)
            }
        }
    }

    val audioPickerLauncher = rememberFilePickerLauncher(
        type = FileKitType.File(extensions = listOf("m4a", "mp3", "ogg", "wav"))
    ) { file ->
        if (file == null) return@rememberFilePickerLauncher
        coroutineScope.launch {
            val bytes = runCatching { file.readBytes() }.getOrNull()
            if (bytes != null) {
                viewModel.onAudioFilePicked(bytes, file.name)
            }
        }
    }

    BackHandler {
        viewModel.onBack()
    }

    var isContentFocused by remember { mutableStateOf(false) }
    var toolbarMode by remember { mutableStateOf(EditorToolbarMode.DEFAULT) }
    val isDark = isSystemInDarkTheme()
    val targetBgColor = draft.color.toBackgroundColor(isDark, MaterialTheme.colorScheme.surface)
    val animatedBgColor by animateColorAsState(
        targetValue = targetBgColor,
        animationSpec = tween(250)
    )

    Scaffold(
        containerColor = animatedBgColor,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = animatedBgColor
                ),
                title = {},
                navigationIcon = {
                    IconButton(onClick = viewModel::onBack) {
                        Icon(
                            painterResource(Res.drawable.ic_arrow_back),
                            contentDescription = stringResource(Res.string.common_action_back)
                        )
                    }
                },
                actions = {
                    if (!draft.isDeleted) {
                        IconButton(onClick = { viewModel.onTogglePin() }) {
                            Icon(
                                painter = painterResource(
                                    if (draft.isPinned) Res.drawable.ic_keep_filled else Res.drawable.ic_keep
                                ),
                                contentDescription = stringResource(
                                    if (draft.isPinned) Res.string.note_action_unpin else Res.string.note_action_pin
                                ),
                                tint = if (draft.isPinned) MaterialTheme.colorScheme.primary else LocalContentColor.current
                            )
                        }
                        IconButton(onClick = { viewModel.onToggleReminder() }) {
                            Icon(
                                painter = painterResource(
                                    if (draft.reminder != null) Res.drawable.ic_notifications_filled else Res.drawable.ic_add_alert
                                ),
                                contentDescription = stringResource(
                                    if (draft.reminder != null) Res.string.note_action_edit_reminder else Res.string.note_action_add_reminder
                                ),
                                tint = if (draft.reminder != null) MaterialTheme.colorScheme.primary else LocalContentColor.current
                            )
                        }
                    }
                    IconButton(onClick = viewModel::onMoreClick) {
                        Icon(painterResource(Res.drawable.ic_more), contentDescription = stringResource(Res.string.common_action_more))
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                // Вложения (фотографии)
                val imageAttachments = uiState.attachments.filter { it.type == AttachmentType.IMAGE }
                if (imageAttachments.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = imageAttachments,
                            key = { _, item -> item.id.value.toString() }
                        ) { index, attachment ->
                            Box(
                                modifier = Modifier
                                    .size(120.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.onAttachmentClick(index) }
                            ) {
                                AsyncImage(
                                    model = attachment.displayUri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (attachment.syncStatus == SyncStatus.PENDING_CREATE) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                } else if (attachment.syncStatus == SyncStatus.SYNC_FAILED) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.error)
                                            .clickable { viewModel.onRetryAttachment(attachment) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_warning),
                                            contentDescription = stringResource(Res.string.note_attachment_retry),
                                            tint = MaterialTheme.colorScheme.onError,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                if (!draft.isDeleted) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f))
                                            .clickable { viewModel.onRemoveAttachment(attachment) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_close),
                                            contentDescription = stringResource(Res.string.note_attachment_remove),
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Заголовок
                BasicTextField(
                    value = draft.title,
                    onValueChange = viewModel::onTitleChange,
                    readOnly = draft.isDeleted,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        .onFocusChanged { if (!it.isFocused) viewModel.onFocusLost() },
                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { innerTextField ->
                        if (draft.title.text.isEmpty()) {
                            Text(
                                stringResource(Res.string.note_editor_title_placeholder),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                        innerTextField()
                    }
                )

                // Chips
                val hasChips = draft.reminder != null || uiState.selectedProject != null || uiState.selectedTags.isNotEmpty()
                if (hasChips) {
                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                        draft.reminder?.let { reminder ->
                            AssistChip(
                                onClick = viewModel::onToggleReminder,
                                label = { Text(reminder.formatDateTimeCompose()) },
                                leadingIcon = {
                                    Icon(
                                        painterResource(Res.drawable.ic_notifications_filled),
                                        contentDescription = null,
                                        modifier = Modifier.size(AssistChipDefaults.IconSize)
                                    )
                                }
                            )
                        }

                        uiState.selectedProject?.let { project ->
                            AssistChip(
                                onClick = viewModel::onProjectClick,
                                label = { Text(project.name) },
                                leadingIcon = {
                                    Icon(
                                        painterResource(Res.drawable.ic_folder),
                                        contentDescription = null,
                                        modifier = Modifier.size(AssistChipDefaults.IconSize)
                                    )
                                }
                            )
                        }

                        uiState.selectedTags.forEach { tag ->
                            AssistChip(
                                onClick = viewModel::onTagsClick,
                                label = { Text(tag.name) },
                                leadingIcon = {
                                    Icon(
                                        painterResource(Res.drawable.ic_label),
                                        contentDescription = null,
                                        modifier = Modifier.size(AssistChipDefaults.IconSize)
                                    )
                                }
                            )
                        }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Контент
                val audioAttachments = uiState.attachments.filter { it.type == AttachmentType.AUDIO }
                if (audioAttachments.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        audioAttachments.forEach { audio ->
                            AudioAttachmentCard(
                                attachment = audio,
                                playbackState = uiState.playbackState,
                                isDownloading = uiState.downloadingAudioId == audio.id.value.toString(),
                                isReadOnly = draft.isDeleted,
                                onTogglePlay = { viewModel.onTogglePlayAudio(audio) },
                                onSeek = viewModel::onSeekAudio,
                                onRetry = { viewModel.onRetryAttachment(audio) },
                                onRemove = { viewModel.onRemoveAttachment(audio) }
                            )
                        }
                    }
                }

                BasicTextField(
                    value = draft.content,
                    onValueChange = viewModel::onContentChange,
                    readOnly = draft.isDeleted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .onFocusChanged {
                            isContentFocused = it.isFocused
                            if (!it.isFocused) {
                                if (toolbarMode == EditorToolbarMode.FORMATTING) {
                                    toolbarMode = EditorToolbarMode.DEFAULT
                                }
                                viewModel.onFocusLost()
                            }
                        }
                        .padding(bottom = 80.dp), // Space for toolbar
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { innerTextField ->
                        if (draft.content.text.isEmpty()) {
                            Text(
                                stringResource(Res.string.note_editor_content_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                        innerTextField()
                    }
                )
            }

            // Floating Toolbar / Audio Recording Bar
            AnimatedVisibility(
                visible = uiState.isRecordingAudio,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                AudioRecordingBar(
                    elapsedMs = uiState.recordingElapsedMs,
                    onCancel = viewModel::onCancelAudioRecordingClick,
                    onStopAndSave = viewModel::onStopAudioRecordingClick
                )
            }

            AnimatedVisibility(
                visible = !draft.isDeleted && !uiState.isRecordingAudio && (!isContentFocused || toolbarMode != EditorToolbarMode.DEFAULT),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(bottom = 16.dp)
            ) {
                FloatingToolbar(
                    mode = toolbarMode,
                    onModeChange = { toolbarMode = it },
                    selectedColor = draft.color,
                    onColorSelect = viewModel::onColorSelect,
                    onUndo = viewModel::onUndo,
                    onRedo = viewModel::onRedo,
                    canUndo = uiState.canUndo,
                    canRedo = uiState.canRedo,
                    onAddClick = viewModel::onAddAttachmentClick,
                    isFormattingEnabled = isContentFocused
                )
            }
        }
    }

    if (uiState.isReminderDialogVisible) {
        ReminderPickerDialog(
            initialReminder = draft.reminder,
            onConfirm = viewModel::onReminderSelect,
            onRemove = if (draft.reminder != null) viewModel::onReminderRemove else null,
            onDismiss = viewModel::onDismissReminderDialog
        )
    }

    if (uiState.isMoreSheetVisible) {
        NoteEditorMoreBottomSheet(
            onDismiss = viewModel::onDismissMoreSheet,
            onProjectClick = viewModel::onProjectClick,
            onTagsClick = viewModel::onTagsClick,
            onArchiveClick = viewModel::onToggleArchive,
            onDeleteClick = viewModel::onDeleteClick,
            onRestoreClick = viewModel::onRestoreClick,
            onDeleteForeverClick = viewModel::onDeleteForeverClick,
            isArchived = draft.isArchived,
            isDeleted = draft.isDeleted,
            selectedProjectName = uiState.selectedProject?.name,
            selectedTagsCount = draft.tagIds.size
        )
    }

    if (uiState.isAttachmentSheetVisible) {
        NoteAttachmentBottomSheet(
            isCameraAvailable = uiState.isCameraAvailable,
            isAudioRecordingAvailable = uiState.isAudioRecordingAvailable,
            onDismiss = viewModel::onDismissAttachmentSheet,
            onTakePhotoClick = viewModel::onTakePhotoClick,
            onAddImageClick = {
                viewModel.onDismissAttachmentSheet()
                imagePickerLauncher.launch()
            },
            onRecordAudioClick = {
                if (uiState.isAudioRecordingAvailable) {
                    viewModel.onRecordAudioClick()
                } else {
                    viewModel.onDismissAttachmentSheet()
                    audioPickerLauncher.launch()
                }
            }
        )
    }

    if (uiState.isCameraPermissionSettingsDialogVisible) {
        ConfirmDialog(
            title = stringResource(Res.string.permission_camera_required_title),
            text = stringResource(Res.string.permission_camera_required_msg),
            confirmText = stringResource(Res.string.permission_action_open_settings),
            dismissText = stringResource(Res.string.common_action_cancel),
            onConfirm = viewModel::onOpenCameraSettingsConfirm,
            onDismiss = viewModel::onDismissCameraSettingsDialog
        )
    }

    if (uiState.isAudioPermissionSettingsDialogVisible) {
        ConfirmDialog(
            title = stringResource(Res.string.permission_audio_required_title),
            text = stringResource(Res.string.permission_audio_required_msg),
            confirmText = stringResource(Res.string.permission_action_open_settings),
            dismissText = stringResource(Res.string.common_action_cancel),
            onConfirm = viewModel::onOpenAudioSettingsConfirm,
            onDismiss = viewModel::onDismissAudioSettingsDialog
        )
    }

    uiState.pendingDeleteAttachment?.let { pending ->
        ConfirmDialog(
            title = stringResource(
                if (pending.type == AttachmentType.AUDIO) {
                    Res.string.note_attachment_delete_audio_title
                } else {
                    Res.string.note_attachment_delete_photo_title
                }
            ),
            text = stringResource(Res.string.note_attachment_delete_dialog_text),
            confirmText = stringResource(Res.string.note_attachment_delete_confirm),
            dismissText = stringResource(Res.string.common_action_cancel),
            isDestructive = true,
            onConfirm = viewModel::onConfirmRemoveAttachment,
            onDismiss = viewModel::onDismissRemoveAttachmentDialog
        )
    }
}

@Composable
private fun AudioRecordingBar(
    elapsedMs: Long,
    onCancel: () -> Unit,
    onStopAndSave: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
            )
            Text(
                text = "${stringResource(Res.string.note_audio_recording)} ${formatDurationMs(elapsedMs)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onCancel) {
                Icon(
                    painter = painterResource(Res.drawable.ic_close),
                    contentDescription = stringResource(Res.string.note_audio_cancel_recording)
                )
            }
            FilledIconButton(
                onClick = onStopAndSave,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_stop),
                    contentDescription = stringResource(Res.string.note_audio_stop_and_save)
                )
            }
        }
    }
}

@Composable
private fun AudioAttachmentCard(
    attachment: NoteAttachment,
    playbackState: AudioPlaybackState,
    isDownloading: Boolean,
    isReadOnly: Boolean,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
) {
    val idKey = attachment.id.value.toString()
    val isCurrent = playbackState.playingId == idKey
    val isPlaying = isCurrent && playbackState.isPlaying
    val totalDurationMs = if (isCurrent && playbackState.durationMs > 0L) {
        playbackState.durationMs
    } else {
        attachment.durationMs ?: 0L
    }
    val currentPosMs = if (isCurrent) playbackState.positionMs else 0L

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isDownloading) {
                Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                }
            } else {
                IconButton(onClick = onTogglePlay) {
                    Icon(
                        painter = painterResource(
                            if (isPlaying) Res.drawable.ic_pause else Res.drawable.ic_play_arrow
                        ),
                        contentDescription = stringResource(
                            if (isPlaying) Res.string.note_audio_pause else Res.string.note_audio_play
                        )
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Slider(
                    value = currentPosMs.toFloat(),
                    onValueChange = { if (isCurrent) onSeek(it.toLong()) },
                    valueRange = 0f..totalDurationMs.coerceAtLeast(1L).toFloat(),
                    enabled = isCurrent && totalDurationMs > 0L,
                    modifier = Modifier.height(24.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (totalDurationMs > 0L) {
                            "${formatDurationMs(currentPosMs)} / ${formatDurationMs(totalDurationMs)}"
                        } else {
                            attachment.fileName
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (attachment.syncStatus == SyncStatus.PENDING_CREATE) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.5.dp
                        )
                    } else if (attachment.syncStatus == SyncStatus.SYNC_FAILED) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_warning),
                            contentDescription = stringResource(Res.string.note_attachment_retry),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable(onClick = onRetry)
                        )
                    }
                }
            }

            if (!isReadOnly) {
                IconButton(onClick = onRemove) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_close),
                        contentDescription = stringResource(Res.string.note_attachment_remove),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun formatDurationMs(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val mm = minutes.toString().padStart(2, '0')
    val ss = seconds.toString().padStart(2, '0')
    return "$mm:$ss"
}

private enum class EditorToolbarMode {
    DEFAULT,
    FORMATTING,
    COLOR_PICKER
}

@Composable
private fun FloatingToolbar(
    mode: EditorToolbarMode,
    onModeChange: (EditorToolbarMode) -> Unit,
    selectedColor: NoteColor?,
    onColorSelect: (NoteColor?) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    canUndo: Boolean,
    canRedo: Boolean,
    onAddClick: () -> Unit,
    isFormattingEnabled: Boolean
) {
    val isDark = isSystemInDarkTheme()
    val fallbackColor = MaterialTheme.colorScheme.surface

    Box(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                fadeIn(tween(200)) togetherWith fadeOut(tween(200))
            }
        ) { currentMode ->
            when (currentMode) {
                EditorToolbarMode.FORMATTING -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = { /* Header */ }) {
                            Icon(painterResource(Res.drawable.ic_format_h1), "Header")
                        }
                        IconButton(onClick = { /* Normal text */ }) {
                            Icon(painterResource(Res.drawable.ic_match_case), "Normal text")
                        }

                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .width(1.dp)
                                .height(24.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )

                        IconButton(onClick = { /* Bold */ }) {
                            Icon(painterResource(Res.drawable.ic_format_bold), "Bold")
                        }
                        IconButton(onClick = { /* Italic */ }) {
                            Icon(painterResource(Res.drawable.ic_format_italic), "Italic")
                        }
                        IconButton(onClick = { /* Underline */ }) {
                            Icon(painterResource(Res.drawable.ic_format_underlined), "Underline")
                        }
                        IconButton(onClick = { /* Strikethrough */ }) {
                            Icon(painterResource(Res.drawable.ic_format_strikethrough), "Strikethrough")
                        }
                        IconButton(onClick = { /* Clear styles */ }) {
                            Icon(painterResource(Res.drawable.ic_format_clear), "Clear styles")
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        IconButton(onClick = { onModeChange(EditorToolbarMode.DEFAULT) }) {
                            Icon(painterResource(Res.drawable.ic_close), stringResource(Res.string.common_action_close))
                        }
                    }
                }

                EditorToolbarMode.COLOR_PICKER -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        IconButton(onClick = { onModeChange(EditorToolbarMode.DEFAULT) }) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_arrow_back),
                                contentDescription = stringResource(Res.string.common_action_back)
                            )
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            noteColorOptions.forEach { noteColor ->
                                val isSelected = noteColor == selectedColor
                                val swatchColor = noteColor.toBackgroundColor(isDark, fallbackColor)
                                val borderColor = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = borderColor,
                                            shape = CircleShape
                                        )
                                        .clickable { onColorSelect(noteColor) }
                                )
                            }
                        }
                    }
                }

                EditorToolbarMode.DEFAULT -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = onUndo, enabled = canUndo) {
                            Icon(painterResource(Res.drawable.ic_undo), contentDescription = stringResource(Res.string.note_editor_action_undo))
                        }
                        IconButton(onClick = onRedo, enabled = canRedo) {
                            Icon(painterResource(Res.drawable.ic_redo), contentDescription = stringResource(Res.string.note_editor_action_redo))
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        FloatingActionButton(
                            onClick = onAddClick,
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
                        ) {
                            Icon(painterResource(Res.drawable.ic_add), contentDescription = stringResource(Res.string.common_action_add))
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(onClick = { onModeChange(EditorToolbarMode.COLOR_PICKER) }) {
                            Icon(painterResource(Res.drawable.ic_color_lens), contentDescription = stringResource(Res.string.note_editor_action_styles))
                        }
                        IconButton(
                            onClick = { onModeChange(EditorToolbarMode.FORMATTING) },
                            enabled = isFormattingEnabled
                        ) {
                            Icon(
                                painterResource(Res.drawable.ic_text_format),
                                contentDescription = stringResource(Res.string.note_editor_action_formatting),
                                tint = if (isFormattingEnabled) LocalContentColor.current else LocalContentColor.current.copy(
                                    alpha = 0.3f
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
