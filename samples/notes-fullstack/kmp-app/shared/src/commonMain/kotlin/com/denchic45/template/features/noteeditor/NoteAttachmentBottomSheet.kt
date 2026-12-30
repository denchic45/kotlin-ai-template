package com.denchic45.template.features.noteeditor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.ic_image
import com.denchic45.template.resources.ic_mic
import com.denchic45.template.resources.ic_photo_camera
import com.denchic45.template.resources.note_add_attachment_title
import com.denchic45.template.resources.note_attachment_add_audio
import com.denchic45.template.resources.note_attachment_add_image
import com.denchic45.template.resources.note_attachment_record_audio
import com.denchic45.template.resources.note_attachment_take_photo
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteAttachmentBottomSheet(
    isCameraAvailable: Boolean,
    isAudioRecordingAvailable: Boolean,
    onDismiss: () -> Unit,
    onTakePhotoClick: () -> Unit,
    onAddImageClick: () -> Unit,
    onRecordAudioClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = contentColorFor(MaterialTheme.colorScheme.surface),
        tonalElevation = 0.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = stringResource(Res.string.note_add_attachment_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp)
            )

            if (isCameraAvailable) {
                AttachmentMenuItem(
                    label = stringResource(Res.string.note_attachment_take_photo),
                    icon = painterResource(Res.drawable.ic_photo_camera),
                    onClick = onTakePhotoClick
                )
            }

            AttachmentMenuItem(
                label = stringResource(Res.string.note_attachment_add_image),
                icon = painterResource(Res.drawable.ic_image),
                onClick = onAddImageClick
            )

            AttachmentMenuItem(
                label = stringResource(
                    if (isAudioRecordingAvailable) {
                        Res.string.note_attachment_record_audio
                    } else {
                        Res.string.note_attachment_add_audio
                    }
                ),
                icon = painterResource(Res.drawable.ic_mic),
                onClick = onRecordAudioClick
            )
        }
    }
}

@Composable
private fun AttachmentMenuItem(
    label: String,
    icon: Painter,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
