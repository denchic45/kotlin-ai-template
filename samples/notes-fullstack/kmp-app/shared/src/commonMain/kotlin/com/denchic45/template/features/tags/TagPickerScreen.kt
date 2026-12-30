package com.denchic45.template.features.tags

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.core.presentation.handlers.BackHandler
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.ic_arrow_back
import com.denchic45.template.resources.ic_close
import com.denchic45.template.resources.ic_label
import com.denchic45.template.resources.ic_search
import com.denchic45.template.resources.tag_picker_empty
import com.denchic45.template.resources.tag_picker_not_found
import com.denchic45.template.resources.tag_picker_search_placeholder
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagPickerScreen(
    selectedTagIds: Set<TagId>,
    viewModel: TagPickerViewModel = koinViewModel(
        parameters = { parametersOf(selectedTagIds) }
    )
) {
    val uiState by viewModel.uiState.collectAsState()

    BackHandler {
        viewModel.onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = viewModel::onBack) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_arrow_back),
                            contentDescription = null
                        )
                    }
                },
                title = {
                    BasicTextField(
                        value = uiState.query,
                        onValueChange = viewModel::onQueryChange,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        decorationBox = { innerTextField ->
                            if (uiState.query.isEmpty()) {
                                Text(
                                    text = stringResource(Res.string.tag_picker_search_placeholder),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            innerTextField()
                        }
                    )
                },
                actions = {
                    if (uiState.query.isNotEmpty()) {
                        IconButton(onClick = viewModel::onClearQuery) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_close),
                                contentDescription = null
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        TagPickerListContent(
            tags = uiState.tags,
            selectedTagIds = uiState.selectedTagIds,
            isLoading = uiState.isLoading,
            onToggleTag = viewModel::onToggleTag,
            emptyIcon = painterResource(
                if (uiState.query.isBlank()) {
                    Res.drawable.ic_label
                } else {
                    Res.drawable.ic_search
                }
            ),
            emptyText = stringResource(
                if (uiState.query.isBlank()) {
                    Res.string.tag_picker_empty
                } else {
                    Res.string.tag_picker_not_found
                }
            ),
            createTagQuery = uiState.query.trim().takeIf { uiState.canCreateTag },
            isCreating = uiState.isCreating,
            onCreateTagClick = viewModel::onCreateTagClick,
            onEditTag = viewModel::onEditTagClick,
            onDeleteTag = viewModel::onDeleteTagClick,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
        )
    }
}
