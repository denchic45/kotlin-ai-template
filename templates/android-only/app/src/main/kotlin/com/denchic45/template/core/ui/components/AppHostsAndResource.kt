package com.denchic45.template.core.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.denchic45.template.R
import com.denchic45.template.core.presentation.error.UiError
import com.denchic45.template.core.presentation.handlers.EventHandler
import com.denchic45.template.core.presentation.handlers.LoadingHandler
import com.denchic45.template.core.presentation.handlers.LoadingState
import com.denchic45.template.core.presentation.handlers.ToastDuration
import com.denchic45.template.core.presentation.handlers.UIEvent
import com.denchic45.template.core.resource.Resource
import com.denchic45.template.core.theme.spacing
import com.denchic45.template.core.ui.extension.asString
import org.koin.compose.koinInject

@Composable
fun AppEventHandlerHost(
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    eventHandler: EventHandler = koinInject()
) {
    val context = LocalContext.current
    val activeSnackbarHostState = LocalSnackbarHostState.current ?: snackbarHostState
    var activeDialog by remember { mutableStateOf<UIEvent.AlertMessage?>(null) }

    LaunchedEffect(eventHandler, activeSnackbarHostState) {
        eventHandler.events.collect { event ->
            when (event) {
                is UIEvent.AlertMessage -> activeDialog = event
                is UIEvent.Toast -> {
                    val duration = if (event.duration == ToastDuration.LONG) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
                    Toast.makeText(context, event.message.asString(context), duration).show()
                }
                is UIEvent.Snackbar -> {
                    val result = activeSnackbarHostState.showSnackbar(
                        message = event.message.asString(context),
                        actionLabel = event.action?.label?.asString(context)
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        event.action?.onClick?.invoke()
                    }
                }
            }
        }
    }

    SnackbarHost(hostState = snackbarHostState, modifier = modifier)

    activeDialog?.let { dialog ->
        AlertDialog(
            onDismissRequest = { activeDialog = null },
            title = { Text(dialog.title.asString()) },
            text = dialog.text?.let { { Text(it.asString()) } },
            confirmButton = {
                TextButton(
                    onClick = {
                        activeDialog = null
                        dialog.confirmAction.onClick()
                    }
                ) { Text(dialog.confirmAction.label.asString()) }
            },
            dismissButton = dialog.dismissAction?.let { dismiss ->
                {
                    TextButton(
                        onClick = {
                            activeDialog = null
                            dismiss.onClick()
                        }
                    ) { Text(dismiss.label.asString()) }
                }
            }
        )
    }
}

@Composable
fun LoadingHost(loadingHandler: LoadingHandler = koinInject()) {
    val loadingState by loadingHandler.loading.collectAsStateWithLifecycle()

    when (val state = loadingState) {
        null -> Unit
        LoadingState.Overlay -> Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.3f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            contentAlignment = Alignment.Center
        ) { CircularProgressIndicator() }
        is LoadingState.Dialog -> AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            text = {
                Column(
                    modifier = Modifier.padding(MaterialTheme.spacing.small),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(MaterialTheme.spacing.medium))
                    Text(state.title.asString())
                }
            }
        )
    }
}

@Composable
fun <T> ResourceContent(
    resource: Resource<T>,
    onRetry: (() -> Unit)? = null,
    onLoading: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    },
    onFailed: @Composable (UiError) -> Unit = { error ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(MaterialTheme.spacing.medium),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(error.title.asString(), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(MaterialTheme.spacing.extraSmall))
                Text(error.message.asString(), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                onRetry?.let {
                    Spacer(Modifier.height(MaterialTheme.spacing.medium))
                    Button(onClick = it) { Text(stringResource(R.string.common_action_retry)) }
                }
            }
        }
    },
    onSuccess: @Composable (T) -> Unit
) {
    when (resource) {
        Resource.Loading -> onLoading()
        is Resource.Failed -> onFailed(resource.error)
        is Resource.Success -> onSuccess(resource.value)
    }
}
