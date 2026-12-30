package com.denchic45.template.core.ui.components

import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.Modifier
import com.denchic45.template.core.presentation.handlers.EventHandler
import com.denchic45.template.core.presentation.handlers.UIEvent
import com.denchic45.template.core.ui.extension.getString
import com.denchic45.template.core.ui.extension.getStringResource
import org.koin.compose.koinInject

@Composable
fun AppEventHandlerHost(
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    eventHandler: EventHandler = koinInject()
) {
    val activeSnackbarHostState = LocalSnackbarHostState.current ?: snackbarHostState
    var activeDialog by remember { mutableStateOf<UIEvent.AlertMessage?>(null) }

    LaunchedEffect(eventHandler, activeSnackbarHostState) {
        eventHandler.events.collect { event ->
            when (event) {
                is UIEvent.AlertMessage -> activeDialog = event
                is UIEvent.Snackbar -> {
                    val result = activeSnackbarHostState.showSnackbar(
                        message = event.message.getString(),
                        actionLabel = event.action?.label?.getString()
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
            title = { Text(dialog.title.getStringResource()) },
            text = dialog.text?.let { { Text(it.getStringResource()) } },
            confirmButton = {
                TextButton(
                    onClick = {
                        activeDialog = null
                        dialog.confirmAction.onClick()
                    }
                ) {
                    Text(dialog.confirmAction.label.getStringResource())
                }
            },
            dismissButton = dialog.dismissAction?.let { dismiss ->
                {
                    TextButton(
                        onClick = {
                            activeDialog = null
                            dismiss.onClick()
                        }
                    ) {
                        Text(dismiss.label.getStringResource())
                    }
                }
            }
        )
    }
}
