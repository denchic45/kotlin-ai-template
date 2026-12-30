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
import androidx.compose.material3.HorizontalDivider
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
import com.denchic45.template.resources.ic_archive
import com.denchic45.template.resources.ic_delete
import com.denchic45.template.resources.ic_folder
import com.denchic45.template.resources.ic_label
import com.denchic45.template.resources.ic_restore_from_trash
import com.denchic45.template.resources.ic_unarchive
import com.denchic45.template.resources.note_action_archive
import com.denchic45.template.resources.note_action_delete
import com.denchic45.template.resources.note_action_delete_forever
import com.denchic45.template.resources.note_action_restore
import com.denchic45.template.resources.note_action_unarchive
import com.denchic45.template.resources.note_more_title
import com.denchic45.template.resources.project_picker_title
import com.denchic45.template.resources.tag_picker_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorMoreBottomSheet(
    onDismiss: () -> Unit,
    onProjectClick: () -> Unit,
    onTagsClick: () -> Unit,
    onArchiveClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onRestoreClick: () -> Unit = {},
    onDeleteForeverClick: () -> Unit = {},
    isArchived: Boolean = false,
    isDeleted: Boolean = false,
    selectedProjectName: String? = null,
    selectedTagsCount: Int = 0,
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
                text = stringResource(Res.string.note_more_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp)
            )

            if (isDeleted) {
                NoteActionMenuItem(
                    label = stringResource(Res.string.note_action_restore),
                    icon = painterResource(Res.drawable.ic_restore_from_trash),
                    onClick = onRestoreClick
                )

                NoteActionMenuItem(
                    label = stringResource(Res.string.note_action_delete_forever),
                    icon = painterResource(Res.drawable.ic_delete),
                    isDestructive = true,
                    onClick = onDeleteForeverClick
                )
            } else {
                NoteActionMenuItem(
                    label = selectedProjectName ?: stringResource(Res.string.project_picker_title),
                    icon = painterResource(Res.drawable.ic_folder),
                    onClick = onProjectClick
                )

                NoteActionMenuItem(
                    label = stringResource(Res.string.tag_picker_title),
                    icon = painterResource(Res.drawable.ic_label),
                    value = selectedTagsCount.takeIf { it > 0 }?.toString(),
                    onClick = onTagsClick
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                NoteActionMenuItem(
                    label = stringResource(
                        if (isArchived) Res.string.note_action_unarchive else Res.string.note_action_archive
                    ),
                    icon = painterResource(
                        if (isArchived) Res.drawable.ic_unarchive else Res.drawable.ic_archive
                    ),
                    onClick = onArchiveClick
                )

                NoteActionMenuItem(
                    label = stringResource(Res.string.note_action_delete),
                    icon = painterResource(Res.drawable.ic_delete),
                    isDestructive = true,
                    onClick = onDeleteClick
                )
            }
        }
    }
}

@Composable
private fun NoteActionMenuItem(
    label: String,
    icon: Painter,
    onClick: () -> Unit,
    value: String? = null,
    isDestructive: Boolean = false
) {
    val contentColor = if (isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val iconColor = if (isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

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
                tint = iconColor
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = contentColor,
                modifier = Modifier.weight(1f)
            )
            if (value != null) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
