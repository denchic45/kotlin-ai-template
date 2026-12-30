/*
 * @component: platform-ui-utils
 * @module: components:compose
 * @targets: jvm
 * @requires: none
 * @dependsOn: platform-ui-utils
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.platform

import java.awt.Desktop
import java.net.URI

actual class UrlHandler {
    actual fun openUrl(url: String) {
        if (Desktop.isDesktopSupported()) {
            val desktop = Desktop.getDesktop()
            if (desktop.isSupported(Desktop.Action.BROWSE)) {
                runCatching { desktop.browse(URI(url)) }
            }
        }
    }
}
