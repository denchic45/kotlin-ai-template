// @component: camera-capture
// @module: components:compose
// @targets: common, android, jvm, ios
// @requires: compose-runtime, kotlinx-coroutines-core
// @dependsOn: none
// @docs: components/docs/camera-capture.md

package com.denchic45.template.components.compose.camera

data class CapturedPhoto(
    val path: String,
    val mimeType: String = "image/jpeg",
)

interface CameraCaptureManager {
    val isAvailable: Boolean
    suspend fun takePhoto(): CapturedPhoto?
}
