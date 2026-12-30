/*
 * @component: dialogs
 * @module: components:compose
 * @targets: ios
 * @requires: compose-ui
 * @dependsOn: dialogs
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
actual fun FullScreenDialog(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        content = content
    )
}
