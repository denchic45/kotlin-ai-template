package com.denchic45.template.features.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.denchic45.template.R
import com.denchic45.template.core.theme.spacing
import org.koin.androidx.compose.koinViewModel

@Composable
fun HomeScreen(viewModel: HomeViewModel = koinViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(MaterialTheme.spacing.large),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.home_title),
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(Modifier.height(MaterialTheme.spacing.small))
        Text(
            text = stringResource(R.string.home_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(MaterialTheme.spacing.medium))
        Text(
            text = "Refreshes: ${uiState.counter}",
            style = MaterialTheme.typography.labelLarge
        )
        Spacer(Modifier.height(MaterialTheme.spacing.large))

        Button(onClick = viewModel::onShowToastClick) {
            Text(stringResource(R.string.home_action_toast))
        }
        Spacer(Modifier.height(MaterialTheme.spacing.small))
        OutlinedButton(onClick = viewModel::onShowSnackbarClick) {
            Text(stringResource(R.string.home_action_snackbar))
        }
        Spacer(Modifier.height(MaterialTheme.spacing.small))
        OutlinedButton(onClick = viewModel::onRefreshClick, enabled = !uiState.isRefreshing) {
            if (uiState.isRefreshing) {
                CircularProgressIndicator(strokeWidth = MaterialTheme.spacing.extraSmall / 2)
            } else {
                Text(stringResource(R.string.home_action_refresh))
            }
        }
        Spacer(Modifier.height(MaterialTheme.spacing.small))
        OutlinedButton(onClick = viewModel::onSimulateErrorClick) {
            Text(stringResource(R.string.home_action_error))
        }
    }
}
