// @component: camera-capture
// @module: components:compose
// @targets: android
// @requires: compose-runtime, kotlinx-coroutines-core, androidx-activity-compose
// @dependsOn: none
// @docs: components/docs/camera-capture.md

package com.denchic45.template.components.compose.camera

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

@Composable
actual fun CameraCaptureHost(cameraCaptureManager: CameraCaptureManager) {
    val androidManager = cameraCaptureManager as? AndroidCameraCaptureManager ?: return

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        androidManager.onCaptureResult(success)
    }

    DisposableEffect(androidManager, launcher) {
        androidManager.attach(launcher = launcher::launch)
        onDispose {
            androidManager.detach()
        }
    }
}
