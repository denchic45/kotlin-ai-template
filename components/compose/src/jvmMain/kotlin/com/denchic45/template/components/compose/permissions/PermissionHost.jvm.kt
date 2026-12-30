// @component: permissions
// @module: components:compose
// @targets: jvm
// @requires: compose-runtime, kotlinx-coroutines-core
// @dependsOn: none
// @docs: components/docs/permissions.md

package com.denchic45.template.components.compose.permissions

import androidx.compose.runtime.Composable

class DesktopPermissionManager : PermissionManager {
    override suspend fun checkStatus(permission: AppPermission): PermissionStatus = PermissionStatus.GRANTED

    override suspend fun request(permission: AppPermission): PermissionStatus = PermissionStatus.GRANTED

    override fun openAppSettings() = Unit
}

@Composable
actual fun PermissionHost(permissionManager: PermissionManager) = Unit
