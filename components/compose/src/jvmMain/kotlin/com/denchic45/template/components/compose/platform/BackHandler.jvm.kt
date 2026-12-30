/*
 * @component: platform-ui-utils
 * @module: components:compose
 * @targets: jvm
 * @requires: compose-runtime
 * @dependsOn: platform-ui-utils
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) {
    val dispatcher = LocalBackDispatcher.current

    DisposableEffect(enabled, onBack) {
        if (enabled) dispatcher.register(onBack)
        onDispose {
            if (enabled) dispatcher.unregister(onBack)
        }
    }
}
