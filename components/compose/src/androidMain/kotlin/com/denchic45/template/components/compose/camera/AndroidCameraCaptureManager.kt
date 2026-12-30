// @component: camera-capture
// @module: components:compose
// @targets: android
// @requires: compose-runtime, kotlinx-coroutines-core, androidx-activity-compose, androidx-core-ktx
// @dependsOn: none
// @docs: components/docs/camera-capture.md

package com.denchic45.template.components.compose.camera

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

class AndroidCameraCaptureManager(
    context: Context,
    private val fileProviderAuthority: String = "${context.applicationContext.packageName}.fileprovider",
) : CameraCaptureManager {

    private val appContext: Context = context.applicationContext
    private val mutex = Mutex()

    private var launcher: ((Uri) -> Unit)? = null
    private var pendingDeferred: CompletableDeferred<Boolean>? = null

    override val isAvailable: Boolean
        get() = appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)

    internal fun attach(launcher: (Uri) -> Unit) {
        this.launcher = launcher
    }

    internal fun detach() {
        this.launcher = null
    }

    internal fun onCaptureResult(success: Boolean) {
        pendingDeferred?.complete(success)
        pendingDeferred = null
    }

    override suspend fun takePhoto(): CapturedPhoto? = mutex.withLock {
        val currentLauncher = launcher ?: return@withLock null
        if (!isAvailable) return@withLock null

        val cameraDir = File(appContext.cacheDir, "camera").apply { mkdirs() }
        val photoFile = File(cameraDir, "photo_${System.currentTimeMillis()}.jpg")
        val photoUri = FileProvider.getUriForFile(appContext, fileProviderAuthority, photoFile)

        val deferred = CompletableDeferred<Boolean>()
        pendingDeferred = deferred
        try {
            currentLauncher(photoUri)
        } catch (_: Throwable) {
            pendingDeferred = null
            photoFile.delete()
            return@withLock null
        }

        val success = deferred.await()
        if (success && photoFile.exists() && photoFile.length() > 0L) {
            CapturedPhoto(path = photoFile.absolutePath)
        } else {
            photoFile.delete()
            null
        }
    }
}
