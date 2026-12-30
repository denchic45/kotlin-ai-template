/*
 * @component: platform-ui-utils
 * @module: components:compose
 * @targets: android
 * @requires: none
 * @dependsOn: platform-ui-utils
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.platform

import android.content.Context
import android.widget.Toast

actual class ToastManager(private val context: Context) {
    actual fun showToast(message: String, toastDuration: ToastDuration) {
        val duration = when (toastDuration) {
            ToastDuration.SHORT -> Toast.LENGTH_SHORT
            ToastDuration.LONG -> Toast.LENGTH_LONG
        }
        Toast.makeText(context, message, duration).show()
    }
}
