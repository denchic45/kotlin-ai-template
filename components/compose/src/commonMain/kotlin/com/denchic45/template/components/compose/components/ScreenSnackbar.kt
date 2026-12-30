/*
 * @component: screen-snackbar
 * @module: components:compose
 * @targets: common, android, jvm, ios
 * @requires: compose-foundation, compose-material3, compose-ui
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.components

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

val LocalSnackbarHostState = compositionLocalOf<SnackbarHostState?> { null }

@Composable
fun RetryableSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    isRetrying: Boolean = false,
    onRetry: (() -> Unit)? = null,
    retryLabel: String = "Retry"
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier.imePadding()
    ) { snackbarData ->
        SwipeToDismissBox(
            state = rememberSwipeToDismissBoxState(),
            backgroundContent = {}
        ) {
            Snackbar(
                modifier = Modifier.padding(16.dp),
                action = if (onRetry != null) {
                    {
                        TextButton(
                            onClick = onRetry,
                            enabled = !isRetrying
                        ) {
                            if (isRetrying) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(text = snackbarData.visuals.actionLabel ?: retryLabel)
                            }
                        }
                    }
                } else {
                    snackbarData.visuals.actionLabel?.let { label ->
                        {
                            TextButton(onClick = { snackbarData.performAction() }) {
                                Text(text = label)
                            }
                        }
                    }
                }
            ) {
                Text(text = snackbarData.visuals.message)
            }
        }
    }
}

@Composable
fun ScreenSnackbarMessageEffect(
    snackbarHostState: SnackbarHostState,
    message: String?,
    actionLabel: String? = null,
    duration: SnackbarDuration = if (actionLabel != null) SnackbarDuration.Indefinite else SnackbarDuration.Short,
    onAction: (() -> Unit)? = null,
    onShown: () -> Unit = {}
) {
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = actionLabel,
            duration = duration
        )
        if (result == SnackbarResult.ActionPerformed) {
            onAction?.invoke()
        }
        onShown()
    }
}
