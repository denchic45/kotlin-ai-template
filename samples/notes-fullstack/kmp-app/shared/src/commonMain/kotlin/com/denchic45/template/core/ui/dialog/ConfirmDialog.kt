package com.denchic45.template.core.ui.dialog

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.window.DialogProperties
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_cancel
import com.denchic45.template.resources.common_action_confirm
import org.jetbrains.compose.resources.stringResource

@Composable
fun ConfirmDialog(
    title: String,
    text: String? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    isDestructive: Boolean = false,
    iconTint: Color = if (isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        AlertDialogDefaults.iconContentColor
    },
    confirmText: String = stringResource(Res.string.common_action_confirm),
    dismissText: String = stringResource(Res.string.common_action_cancel),
    properties: DialogProperties = DialogProperties(),
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        icon = icon?.let {
            {
                Icon(
                    painter = it,
                    contentDescription = null,
                    tint = iconTint,
                )
            }
        },
        title = { Text(text = title) },
        text = text?.let { { Text(text = it) } },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = if (isDestructive) {
                    ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.textButtonColors()
                },
            ) {
                Text(text = confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = dismissText)
            }
        },
        properties = properties,
    )
}
