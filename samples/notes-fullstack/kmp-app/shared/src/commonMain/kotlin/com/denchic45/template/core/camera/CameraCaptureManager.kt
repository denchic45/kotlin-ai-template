package com.denchic45.template.core.camera

data class CapturedPhoto(
    val path: String,
    val mimeType: String = "image/jpeg",
)

interface CameraCaptureManager {
    val isAvailable: Boolean
    suspend fun takePhoto(): CapturedPhoto?
}
