package com.denchic45.template.core.presentation.handlers

import androidx.compose.runtime.Composable

@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) {
    // iOS handles back navigation through navigation controllers and swipe gestures
}
