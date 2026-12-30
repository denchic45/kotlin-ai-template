package com.denchic45.template.features.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import com.denchic45.template.core.presentation.handlers.BackHandler
import com.denchic45.template.data.storage.ThemeMode
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_cancel
import com.denchic45.template.resources.common_action_ok
import com.denchic45.template.resources.ic_arrow_back
import com.denchic45.template.resources.ic_info
import com.denchic45.template.resources.ic_logout
import com.denchic45.template.resources.ic_notifications_filled
import com.denchic45.template.resources.ic_style
import com.denchic45.template.resources.settings_about_description
import com.denchic45.template.resources.settings_about_title
import com.denchic45.template.resources.settings_about_version
import com.denchic45.template.resources.settings_action_logout
import com.denchic45.template.resources.settings_notifications_subtitle
import com.denchic45.template.resources.settings_notifications_title
import com.denchic45.template.resources.settings_theme_dark
import com.denchic45.template.resources.settings_theme_light
import com.denchic45.template.resources.settings_theme_system
import com.denchic45.template.resources.settings_theme_title
import com.denchic45.template.resources.settings_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    BackHandler {
        viewModel.onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(Res.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = viewModel::onBack) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_arrow_back),
                            contentDescription = null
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
                .verticalScroll(rememberScrollState())
        ) {
            SettingsItem(
                icon = painterResource(Res.drawable.ic_style),
                title = stringResource(Res.string.settings_theme_title),
                subtitle = stringResource(uiState.themeMode.labelRes()),
                onClick = viewModel::onThemeClick
            )

            SettingsItem(
                icon = painterResource(Res.drawable.ic_notifications_filled),
                title = stringResource(Res.string.settings_notifications_title),
                subtitle = stringResource(Res.string.settings_notifications_subtitle),
                onClick = { viewModel.onNotificationsToggle(!uiState.notificationsEnabled) },
                trailingContent = {
                    Switch(
                        checked = uiState.notificationsEnabled,
                        onCheckedChange = viewModel::onNotificationsToggle
                    )
                }
            )

            SettingsItem(
                icon = painterResource(Res.drawable.ic_info),
                title = stringResource(Res.string.settings_about_title),
                subtitle = stringResource(Res.string.settings_about_version),
                onClick = viewModel::onAboutClick
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            SettingsItem(
                icon = painterResource(Res.drawable.ic_logout),
                title = stringResource(Res.string.settings_action_logout),
                contentColor = MaterialTheme.colorScheme.error,
                iconTint = MaterialTheme.colorScheme.error,
                onClick = viewModel::onLogoutClick
            )
        }
    }

    if (uiState.isThemeDialogVisible) {
        ThemeSelectionDialog(
            selectedTheme = uiState.themeMode,
            onSelect = viewModel::onThemeSelect,
            onDismiss = viewModel::onDismissThemeDialog
        )
    }

    if (uiState.isAboutDialogVisible) {
        AboutAppDialog(onDismiss = viewModel::onDismissAboutDialog)
    }
}

@Composable
private fun SettingsItem(
    icon: Painter,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = contentColor
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailingContent()
        }
    }
}

@Composable
private fun ThemeSelectionDialog(
    selectedTheme: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(Res.string.settings_theme_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(mode) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = mode == selectedTheme,
                            onClick = { onSelect(mode) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(mode.labelRes()),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.common_action_cancel))
            }
        }
    )
}

@Composable
private fun AboutAppDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(Res.drawable.ic_info),
                contentDescription = null
            )
        },
        title = { Text(text = stringResource(Res.string.settings_about_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(Res.string.settings_about_version),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = stringResource(Res.string.settings_about_description),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.common_action_ok))
            }
        }
    )
}

private fun ThemeMode.labelRes() = when (this) {
    ThemeMode.SYSTEM -> Res.string.settings_theme_system
    ThemeMode.LIGHT -> Res.string.settings_theme_light
    ThemeMode.DARK -> Res.string.settings_theme_dark
}
