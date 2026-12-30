package com.denchic45.template.core.permissions

import androidx.compose.runtime.Composable

class DesktopPermissionManager : PermissionManager {
    override suspend fun checkStatus(permission: AppPermission): PermissionStatus = PermissionStatus.GRANTED

    override suspend fun request(permission: AppPermission): PermissionStatus = PermissionStatus.GRANTED

    override fun openAppSettings() = Unit
}

@Composable
actual fun PermissionHost(permissionManager: PermissionManager) = Unit
