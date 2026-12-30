/*
 * @component: platform-ui-utils
 * @module: components:compose
 * @targets: ios
 * @requires: compose-runtime
 * @dependsOn: platform-ui-utils
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.platform

import androidx.compose.runtime.Composable

@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) {
    // iOS handles back navigation via swipe gestures and UINavigationController.
}
