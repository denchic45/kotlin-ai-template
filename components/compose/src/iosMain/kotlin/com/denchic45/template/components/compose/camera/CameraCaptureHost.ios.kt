// @component: camera-capture
// @module: components:compose
// @targets: ios
// @requires: compose-runtime, kotlinx-coroutines-core
// @dependsOn: none
// @docs: components/docs/camera-capture.md

package com.denchic45.template.components.compose.camera

import androidx.compose.runtime.Composable
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import platform.Foundation.NSDate
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.darwin.NSObject
import kotlin.coroutines.resume

@OptIn(ExperimentalForeignApi::class)
class IosCameraCaptureManager : CameraCaptureManager {

    private val mutex = Mutex()
    private var activeDelegate: NSObject? = null

    override val isAvailable: Boolean
        get() = UIImagePickerController.isSourceTypeAvailable(
            UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera,
        )

    override suspend fun takePhoto(): CapturedPhoto? = mutex.withLock {
        if (!isAvailable) return@withLock null
        val rootViewController = findTopViewController() ?: return@withLock null

        suspendCancellableCoroutine { continuation ->
            val picker = UIImagePickerController().apply {
                sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
            }

            val delegate = object :
                NSObject(),
                UIImagePickerControllerDelegateProtocol,
                UINavigationControllerDelegateProtocol {

                override fun imagePickerController(
                    picker: UIImagePickerController,
                    didFinishPickingMediaWithInfo: Map<Any?, *>,
                ) {
                    val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
                    val savedPath = image?.let(::saveTempJpeg)
                    picker.dismissViewControllerAnimated(true) {
                        activeDelegate = null
                        if (continuation.isActive) {
                            continuation.resume(savedPath?.let { CapturedPhoto(path = it) })
                        }
                    }
                }

                override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
                    picker.dismissViewControllerAnimated(true) {
                        activeDelegate = null
                        if (continuation.isActive) {
                            continuation.resume(null)
                        }
                    }
                }
            }

            activeDelegate = delegate
            picker.delegate = delegate
            rootViewController.presentViewController(picker, animated = true, completion = null)

            continuation.invokeOnCancellation {
                activeDelegate = null
            }
        }
    }

    private fun saveTempJpeg(image: UIImage): String? {
        val data = UIImageJPEGRepresentation(image, 0.9) ?: return null
        val fileName = "photo_${(NSDate().timeIntervalSince1970 * 1000).toLong()}.jpg"
        val path = NSTemporaryDirectory() + fileName
        return if (data.writeToFile(path, atomically = true)) path else null
    }

    private fun findTopViewController(): UIViewController? {
        var controller = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (controller?.presentedViewController != null) {
            controller = controller.presentedViewController
        }
        return controller
    }
}

@Composable
actual fun CameraCaptureHost(cameraCaptureManager: CameraCaptureManager) = Unit
