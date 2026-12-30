// @component: permissions
// @module: components:compose
// @targets: common, android, jvm, ios
// @requires: compose-runtime, kotlinx-coroutines-core
// @dependsOn: none
// @docs: components/docs/permissions.md

package com.denchic45.template.components.compose.permissions

import androidx.compose.runtime.Composable

@Composable
expect fun PermissionHost(permissionManager: PermissionManager)
