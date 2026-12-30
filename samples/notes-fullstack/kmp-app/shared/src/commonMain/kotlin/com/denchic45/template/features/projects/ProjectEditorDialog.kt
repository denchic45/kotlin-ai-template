package com.denchic45.template.features.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.core.ui.extension.getStringResource
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_cancel
import com.denchic45.template.resources.project_editor_action_create
import com.denchic45.template.resources.project_editor_action_delete
import com.denchic45.template.resources.project_editor_action_save
import com.denchic45.template.resources.project_editor_create_title
import com.denchic45.template.resources.project_editor_description_label
import com.denchic45.template.resources.project_editor_description_placeholder
import com.denchic45.template.resources.project_editor_edit_title
import com.denchic45.template.resources.project_editor_name_label
import com.denchic45.template.resources.project_editor_name_placeholder
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ProjectEditorDialog(
    projectId: ProjectId?,
    viewModel: ProjectEditorViewModel = koinViewModel(
        parameters = { parametersOf(projectId) }
    )
) {
    val uiState by viewModel.uiState.collectAsState()

    AlertDialog(
        onDismissRequest = viewModel::onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (uiState.isEditMode) {
                        Res.string.project_editor_edit_title
                    } else {
                        Res.string.project_editor_create_title
                    }
                )
            )
        },
        text = {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.name,
                        onValueChange = viewModel::onNameChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(Res.string.project_editor_name_label)) },
                        placeholder = {
                            Text(stringResource(Res.string.project_editor_name_placeholder))
                        },
                        supportingText = uiState.nameError?.let { error ->
                            { Text(text = error.getStringResource()) }
                        },
                        isError = uiState.nameError != null,
                        singleLine = true,
                        enabled = !uiState.isSaving
                    )

                    OutlinedTextField(
                        value = uiState.description,
                        onValueChange = viewModel::onDescriptionChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(Res.string.project_editor_description_label)) },
                        placeholder = {
                            Text(stringResource(Res.string.project_editor_description_placeholder))
                        },
                        singleLine = false,
                        minLines = 3,
                        maxLines = 5,
                        enabled = !uiState.isSaving
                    )

                    uiState.errorMessage?.let { error ->
                        Text(
                            text = error.getStringResource(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = viewModel::onSaveClick,
                enabled = !uiState.isLoading && !uiState.isSaving
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = stringResource(
                            if (uiState.isEditMode) {
                                Res.string.project_editor_action_save
                            } else {
                                Res.string.project_editor_action_create
                            }
                        )
                    )
                }
            }
        },
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (uiState.isEditMode) {
                    TextButton(
                        onClick = viewModel::onDeleteClick,
                        enabled = !uiState.isLoading && !uiState.isSaving,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(text = stringResource(Res.string.project_editor_action_delete))
                    }
                    Spacer(modifier = Modifier.size(4.dp))
                }
                TextButton(
                    onClick = viewModel::onDismiss,
                    enabled = !uiState.isSaving
                ) {
                    Text(text = stringResource(Res.string.common_action_cancel))
                }
            }
        }
    )
}
