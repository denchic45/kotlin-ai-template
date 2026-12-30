package com.denchic45.template.features.tags

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.api.tag.model.TagResponse
import com.denchic45.template.core.ui.components.EmptyContent
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_edit
import com.denchic45.template.resources.ic_add
import com.denchic45.template.resources.ic_delete
import com.denchic45.template.resources.ic_edit
import com.denchic45.template.resources.ic_label
import com.denchic45.template.resources.tag_editor_action_delete
import com.denchic45.template.resources.tag_picker_create_format
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TagPickerListContent(
    tags: List<TagResponse>,
    selectedTagIds: Set<TagId>,
    isLoading: Boolean,
    onToggleTag: (TagId) -> Unit,
    emptyIcon: Painter,
    emptyText: String,
    modifier: Modifier = Modifier,
    createTagQuery: String? = null,
    isCreating: Boolean = false,
    onCreateTagClick: (() -> Unit)? = null,
    onEditTag: ((TagId) -> Unit)? = null,
    onDeleteTag: ((TagId) -> Unit)? = null
) {
    val canCreate = !createTagQuery.isNullOrBlank() && onCreateTagClick != null

    when {
        isLoading -> {
            Box(
                modifier = modifier,
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        tags.isEmpty() && !canCreate -> {
            Box(
                modifier = modifier,
                contentAlignment = Alignment.Center
            ) {
                EmptyContent(
                    iconPainter = emptyIcon,
                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    fillMaxSize = false,
                    title = { Text(text = emptyText) }
                )
            }
        }

        else -> {
            LazyColumn(modifier = modifier) {
                if (canCreate) {
                    item(key = "create_tag") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isCreating) { onCreateTagClick() }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isCreating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_add),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(20.dp))
                            Text(
                                text = stringResource(
                                    Res.string.tag_picker_create_format,
                                    createTagQuery
                                ),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                items(tags, key = { it.id.value }) { tag ->
                    val isChecked = tag.id in selectedTagIds
                    var menuExpanded by remember { mutableStateOf(false) }

                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onToggleTag(tag.id) },
                                    onLongClick = if (onEditTag != null || onDeleteTag != null) {
                                        { menuExpanded = true }
                                    } else null
                                )
                                .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_label),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(20.dp))
                            Text(
                                text = tag.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { onToggleTag(tag.id) }
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            offset = DpOffset(x = 16.dp, y = 0.dp)
                        ) {
                            onEditTag?.let { edit ->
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
                                        edit(tag.id)
                                    }
                                )
                            }
                            onDeleteTag?.let { delete ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(Res.string.tag_editor_action_delete),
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
                                        delete(tag.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
