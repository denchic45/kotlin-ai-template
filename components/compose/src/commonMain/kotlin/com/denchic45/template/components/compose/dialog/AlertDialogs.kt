/*
 * @component: dialogs
 * @module: components:compose
 * @targets: common, android, jvm, ios
 * @requires: compose-foundation, compose-material3, compose-ui
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.dialog

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.window.DialogProperties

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
    confirmText: String = "Confirm",
    dismissText: String = "Cancel",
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

@Composable
fun InfoDialog(
    title: String,
    text: String? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    iconTint: Color = AlertDialogDefaults.iconContentColor,
    confirmText: String = "OK",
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
            TextButton(onClick = onDismiss) {
                Text(text = confirmText)
            }
        },
        properties = properties,
    )
}

@Composable
fun TextInputDialog(
    title: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    initialValue: String = "",
    label: String? = null,
    placeholder: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    allowBlank: Boolean = false,
    icon: Painter? = null,
    iconTint: Color = AlertDialogDefaults.iconContentColor,
    confirmText: String = "Save",
    dismissText: String = "Cancel",
    properties: DialogProperties = DialogProperties(),
) {
    var value by remember(initialValue) { mutableStateOf(initialValue) }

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
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.fillMaxWidth(),
                label = label?.let { { Text(text = it) } },
                placeholder = placeholder?.let { { Text(text = it) } },
                supportingText = supportingText?.let { { Text(text = it) } },
                isError = isError,
                singleLine = singleLine,
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value) },
                enabled = allowBlank || value.isNotBlank(),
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
