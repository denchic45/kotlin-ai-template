package com.denchic45.template.features.tags

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.ic_add
import com.denchic45.template.resources.ic_label
import com.denchic45.template.resources.tag_picker_add
import com.denchic45.template.resources.tag_picker_empty
import com.denchic45.template.resources.tag_picker_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagPickerSheet(
    initialTagIds: Set<TagId>,
    onDismiss: () -> Unit,
    viewModel: TagPickerViewModel = koinViewModel(
        parameters = { parametersOf(initialTagIds) }
    )
) {
    val uiState by viewModel.uiState.collectAsState()

    ModalBottomSheet(
        onDismissRequest = {
            viewModel.onBack()
            onDismiss()
        },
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.tag_picker_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        onDismiss()
                        viewModel.onAddTagClick()
                    }
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_add),
                        contentDescription = stringResource(Res.string.tag_picker_add)
                    )
                }
            }

            TagPickerListContent(
                tags = uiState.tags,
                selectedTagIds = uiState.selectedTagIds,
                isLoading = uiState.isLoading,
                onToggleTag = viewModel::onToggleTag,
                emptyIcon = painterResource(Res.drawable.ic_label),
                emptyText = stringResource(Res.string.tag_picker_empty),
                onEditTag = viewModel::onEditTagClick,
                onDeleteTag = viewModel::onDeleteTagClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 220.dp)
            )
        }
    }
}
