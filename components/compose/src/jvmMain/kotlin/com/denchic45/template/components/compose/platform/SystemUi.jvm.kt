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

@Composable
actual fun SystemUiSync(interactor: SystemUiInteractor) {
    // No system status bar icon styling on JVM Desktop.
}
