/*
 * @component: platform-ui-utils
 * @module: components:compose
 * @targets: ios
 * @requires: none
 * @dependsOn: platform-ui-utils
 * @docs: components/INDEX.md
 * @note: No-op stub — prefer Snackbar/overlay host or wire a UIKit toast banner in your iOS host.
 */
package com.denchic45.template.components.compose.platform

actual class ToastManager {
    actual fun showToast(message: String, toastDuration: ToastDuration) {
        // No built-in toast API on iOS.
    }
}
