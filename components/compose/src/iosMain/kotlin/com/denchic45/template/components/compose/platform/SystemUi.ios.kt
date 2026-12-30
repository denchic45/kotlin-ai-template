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
actual fun SystemUiSync(interactor: SystemUiInteractor) {
    // Status bar appearance on iOS is managed by UIViewController / SwiftUI host.
}
