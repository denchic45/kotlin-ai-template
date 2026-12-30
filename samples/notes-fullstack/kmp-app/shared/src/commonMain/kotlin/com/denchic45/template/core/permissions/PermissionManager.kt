package com.denchic45.template.core.permissions

sealed interface AppPermission {
    data object Notifications : AppPermission
    data object Camera : AppPermission
    data object RecordAudio : AppPermission
    data object ReadImages : AppPermission
    data object ReadVideo : AppPermission
    data object Contacts : AppPermission
    data class Location(val background: Boolean = false) : AppPermission
    data object Bluetooth : AppPermission
}

enum class PermissionStatus {
    GRANTED,
    DENIED,
    PERMANENTLY_DENIED,
}

interface PermissionManager {
    suspend fun checkStatus(permission: AppPermission): PermissionStatus
    suspend fun request(permission: AppPermission): PermissionStatus
    fun openAppSettings()
}
