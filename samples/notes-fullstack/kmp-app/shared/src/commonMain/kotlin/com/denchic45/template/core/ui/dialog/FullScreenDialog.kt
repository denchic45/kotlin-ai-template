package com.denchic45.template.core.ui.dialog

import androidx.compose.runtime.Composable

@Composable
expect fun FullScreenDialog(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit
)