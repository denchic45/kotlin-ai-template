package com.denchic45.template.core.camera

import androidx.compose.runtime.Composable

class DesktopCameraCaptureManager : CameraCaptureManager {
    override val isAvailable: Boolean = false

    override suspend fun takePhoto(): CapturedPhoto? = null
}

@Composable
actual fun CameraCaptureHost(cameraCaptureManager: CameraCaptureManager) = Unit
