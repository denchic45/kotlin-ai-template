// @component: camera-capture
// @module: components:compose
// @targets: jvm
// @requires: compose-runtime, kotlinx-coroutines-core
// @dependsOn: none
// @docs: components/docs/camera-capture.md

package com.denchic45.template.components.compose.camera

import androidx.compose.runtime.Composable

class DesktopCameraCaptureManager : CameraCaptureManager {
    override val isAvailable: Boolean = false

    override suspend fun takePhoto(): CapturedPhoto? = null
}

@Composable
actual fun CameraCaptureHost(cameraCaptureManager: CameraCaptureManager) = Unit
