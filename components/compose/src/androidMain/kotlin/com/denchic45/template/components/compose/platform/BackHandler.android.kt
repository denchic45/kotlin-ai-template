/*
 * @component: platform-ui-utils
 * @module: components:compose
 * @targets: android
 * @requires: androidx-activity-compose
 * @dependsOn: platform-ui-utils
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.platform

import androidx.compose.runtime.Composable
import androidx.activity.compose.BackHandler as AndroidBackHandler

@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) {
    AndroidBackHandler(enabled = enabled, onBack = onBack)
}
