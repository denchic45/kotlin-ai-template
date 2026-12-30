/*
 * @component: platform-ui-utils
 * @module: components:compose
 * @targets: common, android, jvm, ios
 * @requires: none
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.platform

expect class UrlHandler {
    fun openUrl(url: String)
}
