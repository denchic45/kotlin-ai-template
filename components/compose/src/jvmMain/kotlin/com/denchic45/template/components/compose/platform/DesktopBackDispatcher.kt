/*
 * @component: platform-ui-utils
 * @module: components:compose
 * @targets: jvm
 * @requires: compose-runtime
 * @dependsOn: platform-ui-utils
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.platform

import androidx.compose.runtime.compositionLocalOf

class DesktopBackDispatcher {
    private val handlers = mutableListOf<() -> Unit>()

    fun register(handler: () -> Unit) {
        handlers.add(handler)
    }

    fun unregister(handler: () -> Unit) {
        handlers.remove(handler)
    }

    fun onBackPressed(): Boolean {
        val lastHandler = handlers.lastOrNull() ?: return false
        lastHandler()
        return true
    }
}

val LocalBackDispatcher = compositionLocalOf { DesktopBackDispatcher() }
