package com.denchic45.template.core.notifications

interface NotificationPermissionManager {
    fun hasPermission(): Boolean
    suspend fun requestPermission(): Boolean
}
