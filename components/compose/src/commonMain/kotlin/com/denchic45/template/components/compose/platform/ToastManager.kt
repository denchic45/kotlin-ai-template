/*
 * @component: platform-ui-utils
 * @module: components:compose
 * @targets: common, android, jvm, ios
 * @requires: none
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.platform

expect class ToastManager {
    fun showToast(message: String, toastDuration: ToastDuration)
}

enum class ToastDuration(val millis: Long) {
    SHORT(2_000L),
    LONG(4_000L)
}
