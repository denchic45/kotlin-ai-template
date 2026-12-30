package com.denchic45.template.features.projects

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.core.presentation.handlers.BackHandler
import com.denchic45.template.core.resource.CacheableResource
import com.denchic45.template.core.resource.getValueOrNull
import com.denchic45.template.core.ui.components.EmptyContent
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.ic_add
import com.denchic45.template.resources.ic_arrow_back
import com.denchic45.template.resources.ic_folder
import com.denchic45.template.resources.ic_inbox
import com.denchic45.template.resources.project_picker_add
import com.denchic45.template.resources.project_picker_empty
import com.denchic45.template.resources.project_picker_none
import com.denchic45.template.resources.project_picker_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectPickerScreen(
    selectedProjectId: ProjectId?,
    viewModel: ProjectPickerViewModel = koinViewModel(
        parameters = { parametersOf(selectedProjectId) }
    )
) {
    val projectsResource by viewModel.projects.collectAsState()
    val projects = projectsResource.getValueOrNull() ?: emptyList()

    BackHandler {
        viewModel.onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(Res.string.project_picker_title)) },
                navigationIcon = {
                    IconButton(onClick = viewModel::onBack) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_arrow_back),
                            contentDescription = null
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::onAddProjectClick) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_add),
                            contentDescription = stringResource(Res.string.project_picker_add)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            ProjectPickerItem(
                label = stringResource(Res.string.project_picker_none),
                icon = painterResource(Res.drawable.ic_inbox),
                isSelected = viewModel.initialProjectId == null,
                onClick = { viewModel.onProjectClick(null) }
            )

            when {
                projectsResource is CacheableResource.Loading && projects.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                projects.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyContent(
                            iconPainter = painterResource(Res.drawable.ic_folder),
                            iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                            title = { Text(text = stringResource(Res.string.project_picker_empty)) }
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(projects, key = { it.id.value }) { project ->
                            ProjectPickerItem(
                                label = project.name,
                                icon = painterResource(Res.drawable.ic_folder),
                                isSelected = viewModel.initialProjectId == project.id,
                                onClick = { viewModel.onProjectClick(project.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectPickerItem(
    label: String,
    icon: Painter,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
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
                tint = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
