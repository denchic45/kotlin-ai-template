// @component: permissions
// @module: components:compose
// @targets: android
// @requires: compose-runtime, kotlinx-coroutines-core, androidx-activity-compose, androidx-core-ktx
// @dependsOn: none
// @docs: components/docs/permissions.md

package com.denchic45.template.components.compose.permissions

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.lang.ref.WeakReference

class AndroidPermissionManager(
    private val context: Context,
) : PermissionManager {

    private val appContext: Context = context.applicationContext
    private val mutex = Mutex()

    private var activityRef: WeakReference<Activity>? = null
    private var launcher: ((Array<String>) -> Unit)? = null
    private var pendingDeferred: CompletableDeferred<Map<String, Boolean>>? = null

    internal fun attach(
        activity: Activity?,
        launcher: (Array<String>) -> Unit,
    ) {
        this.activityRef = activity?.let(::WeakReference)
        this.launcher = launcher
    }

    internal fun detach() {
        this.activityRef = null
        this.launcher = null
    }

    internal fun onPermissionsResult(results: Map<String, Boolean>) {
        pendingDeferred?.complete(results)
        pendingDeferred = null
    }

    override suspend fun checkStatus(permission: AppPermission): PermissionStatus {
        val manifestPermissions = permission.toManifestPermissions()
        if (manifestPermissions.isEmpty()) return PermissionStatus.GRANTED

        if (permission is AppPermission.Location) {
            return checkLocationStatus(permission.background)
        }

        val allGranted = manifestPermissions.all(::isGranted)
        return if (allGranted) {
            PermissionStatus.GRANTED
        } else {
            resolveDeniedStatus(manifestPermissions)
        }
    }

    override suspend fun request(permission: AppPermission): PermissionStatus = mutex.withLock {
        val currentStatus = checkStatus(permission)
        if (currentStatus == PermissionStatus.GRANTED) {
            return@withLock PermissionStatus.GRANTED
        }

        if (permission is AppPermission.Location && permission.background && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val foregroundPermissions = arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            )
            if (!isForegroundLocationGranted()) {
                requestManifestPermissions(foregroundPermissions)
                if (!isForegroundLocationGranted()) {
                    return@withLock resolveDeniedStatus(foregroundPermissions.toList())
                }
            }

            val backgroundPermissions = arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            requestManifestPermissions(backgroundPermissions)
            return@withLock if (isGranted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
                PermissionStatus.GRANTED
            } else {
                resolveDeniedStatus(backgroundPermissions.toList())
            }
        }

        val manifestPermissions = permission.toManifestPermissions()
        if (manifestPermissions.isEmpty()) return@withLock PermissionStatus.GRANTED

        requestManifestPermissions(manifestPermissions.toTypedArray())
        checkStatus(permission)
    }

    override fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", appContext.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(intent)
    }

    private suspend fun requestManifestPermissions(permissions: Array<String>): Map<String, Boolean> {
        val currentLauncher = launcher ?: return emptyMap()
        val deferred = CompletableDeferred<Map<String, Boolean>>()
        pendingDeferred = deferred
        currentLauncher(permissions)
        return deferred.await()
    }

    private fun checkLocationStatus(background: Boolean): PermissionStatus {
        val foregroundGranted = isForegroundLocationGranted()
        if (!foregroundGranted) {
            return resolveDeniedStatus(
                listOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }

        if (!background || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return PermissionStatus.GRANTED
        }

        return if (isGranted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
            PermissionStatus.GRANTED
        } else {
            resolveDeniedStatus(listOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION))
        }
    }

    private fun isForegroundLocationGranted(): Boolean {
        return isGranted(Manifest.permission.ACCESS_FINE_LOCATION) ||
            isGranted(Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    private fun isGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            permission,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun resolveDeniedStatus(permissions: List<String>): PermissionStatus {
        val activity = activityRef?.get() ?: return PermissionStatus.DENIED
        val hasRationale = permissions
            .filterNot(::isGranted)
            .any { ActivityCompat.shouldShowRequestPermissionRationale(activity, it) }

        return if (hasRationale) {
            PermissionStatus.DENIED
        } else {
            PermissionStatus.PERMANENTLY_DENIED
        }
    }
}

private fun AppPermission.toManifestPermissions(): List<String> = when (this) {
    AppPermission.Notifications -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            emptyList()
        }
    }

    AppPermission.Camera -> listOf(Manifest.permission.CAMERA)
    AppPermission.RecordAudio -> listOf(Manifest.permission.RECORD_AUDIO)

    AppPermission.ReadImages -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    AppPermission.ReadVideo -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    AppPermission.Contacts -> listOf(Manifest.permission.READ_CONTACTS)

    is AppPermission.Location -> buildList {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (background && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            add(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }
    }

    AppPermission.Bluetooth -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
            )
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }
}
