package com.denchic45.template.features.projects

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.denchic45.template.api.note.model.NoteContext
import com.denchic45.template.core.resource.getValueOrNull
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_edit
import com.denchic45.template.resources.common_nav_projects
import com.denchic45.template.resources.context_picker_all_notes
import com.denchic45.template.resources.context_picker_archive
import com.denchic45.template.resources.context_picker_inbox
import com.denchic45.template.resources.context_picker_title
import com.denchic45.template.resources.context_picker_trash
import com.denchic45.template.resources.ic_add
import com.denchic45.template.resources.ic_archive
import com.denchic45.template.resources.ic_delete
import com.denchic45.template.resources.ic_edit
import com.denchic45.template.resources.ic_folder
import com.denchic45.template.resources.ic_inbox
import com.denchic45.template.resources.ic_notes
import com.denchic45.template.resources.project_editor_action_delete
import com.denchic45.template.resources.project_picker_add
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContextPickerSheet(
    initialContext: NoteContext,
    onDismiss: () -> Unit,
    viewModel: ContextPickerViewModel = koinViewModel(parameters = { parametersOf(initialContext) })
) {
    val state by viewModel.state.collectAsState()
    val projectsResource by viewModel.projects.collectAsState()
    val projects = projectsResource.getValueOrNull() ?: emptyList()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = contentColorFor(MaterialTheme.colorScheme.surface),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = stringResource(Res.string.context_picker_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Группа: Оперативные
                item {
                    ContextMenuItem(
                        label = stringResource(Res.string.context_picker_inbox),
                        icon = painterResource(Res.drawable.ic_inbox),
                        count = state.inboxCount,
                        isSelected = state.selectedContext is NoteContext.Inbox,
                        onClick = {
                            viewModel.onContextClick(NoteContext.Inbox)
                        }
                    )
                }
                item {
                    ContextMenuItem(
                        label = stringResource(Res.string.context_picker_all_notes),
                        icon = painterResource(Res.drawable.ic_notes),
                        count = state.allCount,
                        isSelected = state.selectedContext is NoteContext.All,
                        onClick = {
                            viewModel.onContextClick(NoteContext.All)
                        }
                    )
                }

                // Группа: Организация
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(Res.string.common_nav_projects),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(projects) { project ->
                    ContextMenuItem(
                        label = project.name,
                        icon = painterResource(Res.drawable.ic_folder),
                        count = state.projectCounts[project.id] ?: 0,
                        isSelected = (state.selectedContext as? NoteContext.Project)?.id == project.id,
                        onClick = {
                            viewModel.onContextClick(
                                NoteContext.Project(
                                    project.id,
                                    project.name
                                )
                            )
                        },
                        onEditClick = {
                            onDismiss()
                            viewModel.onEditProjectClick(project.id)
                        },
                        onDeleteClick = {
                            viewModel.onRemoveProjectClick(project.id)
                        }
                    )
                }

                item {
                    ContextMenuItem(
                        label = stringResource(Res.string.project_picker_add),
                        icon = painterResource(Res.drawable.ic_add),
                        isSelected = false,
                        onClick = {
                            onDismiss()
                            viewModel.onAddProjectClick()
                        }
                    )
                }

                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }

                // Группа: Служебные
                item {
                    ContextMenuItem(
                        label = stringResource(Res.string.context_picker_archive),
                        icon = painterResource(Res.drawable.ic_archive),
                        isSelected = state.selectedContext is NoteContext.Archive,
                        onClick = {
                            viewModel.onContextClick(NoteContext.Archive)
                        }
                    )
                }
                item {
                    ContextMenuItem(
                        label = stringResource(Res.string.context_picker_trash),
                        icon = painterResource(Res.drawable.ic_delete),
                        count = state.trashCount,
                        isSelected = state.selectedContext is NoteContext.Trash,
                        onClick = {
                            viewModel.onContextClick(NoteContext.Trash)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContextMenuItem(
    label: String,
    icon: Painter,
    isSelected: Boolean,
    onClick: () -> Unit,
    count: Int? = null,
    onEditClick: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
    ) {
        Surface(
            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = if (onEditClick != null || onDeleteClick != null) {
                            { menuExpanded = true }
                        } else null
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = icon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
                if (count != null && count > 0) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            onEditClick?.let { edit ->
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.common_action_edit)) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_edit),
                            contentDescription = null
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        edit()
                    }
                )
            }
            onDeleteClick?.let { delete ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(Res.string.project_editor_action_delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_delete),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        delete()
                    }
                )
            }
        }
    }
}
