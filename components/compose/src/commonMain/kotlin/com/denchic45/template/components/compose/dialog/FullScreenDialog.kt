/*
 * @component: dialogs
 * @module: components:compose
 * @targets: common, android, jvm, ios
 * @requires: compose-runtime
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.dialog

import androidx.compose.runtime.Composable

@Composable
expect fun FullScreenDialog(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit
)
