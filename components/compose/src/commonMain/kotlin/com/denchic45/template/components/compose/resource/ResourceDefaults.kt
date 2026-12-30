/*
 * @component: cacheable-resource-ui
 * @module: components:compose
 * @targets: common, android, jvm, ios
 * @requires: compose-foundation, compose-material3, compose-ui
 * @dependsOn: network-bound-resource, pull-to-refresh
 * @docs: components/docs/resource-wrappers.md
 */
package com.denchic45.template.components.compose.resource

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.denchic45.template.components.compose.components.EmptyContent

@Composable
fun DefaultLoadingContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
fun BoxScope.DefaultCachedErrorSnackbar(
    message: String?,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onRetry: (() -> Unit)? = null,
    retrying: Boolean = false,
    retryLabel: String = "Retry"
) {
    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Indefinite
            )
        } else {
            snackbarHostState.currentSnackbarData?.dismiss()
        }
    }

    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .imePadding()
    ) { snackbarData ->
        SwipeToDismissBox(
            state = rememberSwipeToDismissBoxState(),
            backgroundContent = {}
        ) {
            Snackbar(
                modifier = Modifier.padding(16.dp),
                action = onRetry?.let {
                    {
                        TextButton(onClick = onRetry) {
                            if (!retrying) {
                                Text(retryLabel)
                            } else {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.5.dp
                                )
                            }
                        }
                    }
                }
            ) {
                Text(snackbarData.visuals.message)
            }
        }
    }
}

@Composable
fun DefaultFailedContent(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    iconPainter: Painter? = null,
    isRetrying: Boolean = false,
    onRetry: (() -> Unit)? = null,
    retryLabel: String = "Retry"
) {
    EmptyContent(
        modifier = modifier,
        iconPainter = iconPainter,
        title = { Text(text = title, textAlign = TextAlign.Center) },
        description = description?.let {
            { Text(text = it, textAlign = TextAlign.Center) }
        },
        action = onRetry?.let {
            {
                Column(
                    Modifier
                        .height(48.dp)
                        .padding(top = 8.dp)
                ) {
                    if (!isRetrying) {
                        Button(onClick = onRetry) {
                            Text(retryLabel)
                        }
                    } else {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    )
}
