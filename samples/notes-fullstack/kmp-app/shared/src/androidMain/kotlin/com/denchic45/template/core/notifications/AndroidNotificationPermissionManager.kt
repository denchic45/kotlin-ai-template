package com.denchic45.template.core.notifications

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

class AndroidNotificationPermissionManager(
    private val context: Context
) : NotificationPermissionManager {

    @Volatile
    private var permissionRequester: (suspend () -> Boolean)? = null

    fun setPermissionRequester(requester: suspend () -> Boolean) {
        permissionRequester = requester
    }

    fun clearPermissionRequester() {
        permissionRequester = null
    }

    override fun hasPermission(): Boolean {
        val notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!notificationsEnabled) return false

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    override suspend fun requestPermission(): Boolean {
        if (hasPermission()) return true
        return permissionRequester?.invoke() ?: false
    }
}
