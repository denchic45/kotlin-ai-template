/*
 * @component: platform-ui-utils
 * @module: components:compose
 * @targets: jvm
 * @requires: none
 * @dependsOn: platform-ui-utils
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.platform

actual class ToastManager(
    private val onToast: (message: String, duration: ToastDuration) -> Unit = { _, _ -> }
) {
    actual fun showToast(message: String, toastDuration: ToastDuration) {
        onToast(message, toastDuration)
    }
}
