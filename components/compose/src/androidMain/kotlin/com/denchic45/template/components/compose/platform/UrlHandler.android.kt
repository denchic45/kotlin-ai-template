/*
 * @component: platform-ui-utils
 * @module: components:compose
 * @targets: android
 * @requires: androidx-core-ktx
 * @dependsOn: platform-ui-utils
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.platform

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

actual class UrlHandler(private val context: Context) {
    actual fun openUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
