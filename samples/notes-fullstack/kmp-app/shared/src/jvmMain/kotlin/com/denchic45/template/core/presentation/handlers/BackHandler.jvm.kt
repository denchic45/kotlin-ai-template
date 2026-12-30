package com.denchic45.template.core.presentation.handlers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import com.denchic45.template.core.LocalBackDispatcher

@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) {
    val dispatcher = LocalBackDispatcher.current

    DisposableEffect(enabled, onBack) {
        if (enabled) {
            dispatcher.register(onBack)
        }
        onDispose {
            if (enabled) {
                dispatcher.unregister(onBack)
            }
        }
    }
}