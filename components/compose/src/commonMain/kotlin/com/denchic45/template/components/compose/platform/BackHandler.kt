/*
 * @component: platform-ui-utils
 * @module: components:compose
 * @targets: common, android, jvm, ios
 * @requires: compose-runtime
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.platform

import androidx.compose.runtime.Composable

@Composable
expect fun BackHandler(enabled: Boolean = true, onBack: () -> Unit)
