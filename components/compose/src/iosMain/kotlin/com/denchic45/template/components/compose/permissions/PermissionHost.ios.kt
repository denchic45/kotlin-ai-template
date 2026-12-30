// @component: permissions
// @module: components:compose
// @targets: ios
// @requires: compose-runtime, kotlinx-coroutines-core
// @dependsOn: none
// @docs: components/docs/permissions.md

package com.denchic45.template.components.compose.permissions

import androidx.compose.runtime.Composable
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVMediaTypeAudio
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.Foundation.NSURL
import platform.Photos.PHAuthorizationStatusAuthorized
import platform.Photos.PHAuthorizationStatusLimited
import platform.Photos.PHAuthorizationStatusNotDetermined
import platform.Photos.PHPhotoLibrary
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume

class IosPermissionManager : PermissionManager {

    override suspend fun checkStatus(permission: AppPermission): PermissionStatus = when (permission) {
        AppPermission.Notifications -> checkNotificationsStatus()
        AppPermission.Camera -> checkAvStatus(AVMediaTypeVideo)
        AppPermission.RecordAudio -> checkAvStatus(AVMediaTypeAudio)
        AppPermission.ReadImages,
        AppPermission.ReadVideo,
        -> checkPhotosStatus()

        AppPermission.Contacts,
        is AppPermission.Location,
        AppPermission.Bluetooth,
        -> PermissionStatus.DENIED
    }

    override suspend fun request(permission: AppPermission): PermissionStatus = when (permission) {
        AppPermission.Notifications -> requestNotifications()
        AppPermission.Camera -> requestAvPermission(AVMediaTypeVideo)
        AppPermission.RecordAudio -> requestAvPermission(AVMediaTypeAudio)
        AppPermission.ReadImages,
        AppPermission.ReadVideo,
        -> requestPhotosPermission()

        AppPermission.Contacts,
        is AppPermission.Location,
        AppPermission.Bluetooth,
        -> PermissionStatus.DENIED
    }

    override fun openAppSettings() {
        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
        UIApplication.sharedApplication.openURL(url)
    }

    private suspend fun checkNotificationsStatus(): PermissionStatus = suspendCancellableCoroutine { cont ->
        UNUserNotificationCenter.currentNotificationCenter().getNotificationSettingsWithCompletionHandler { settings ->
            val status = when (settings?.authorizationStatus) {
                UNAuthorizationStatusAuthorized,
                UNAuthorizationStatusProvisional,
                UNAuthorizationStatusEphemeral,
                -> PermissionStatus.GRANTED

                UNAuthorizationStatusNotDetermined -> PermissionStatus.DENIED
                else -> PermissionStatus.PERMANENTLY_DENIED
            }
            cont.resume(status)
        }
    }

    private suspend fun requestNotifications(): PermissionStatus = suspendCancellableCoroutine { cont ->
        val options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge
        UNUserNotificationCenter.currentNotificationCenter()
            .requestAuthorizationWithOptions(options) { granted, _ ->
                cont.resume(if (granted) PermissionStatus.GRANTED else PermissionStatus.PERMANENTLY_DENIED)
            }
    }

    private fun checkAvStatus(mediaType: platform.AVFoundation.AVMediaType): PermissionStatus {
        return when (AVCaptureDevice.authorizationStatusForMediaType(mediaType)) {
            AVAuthorizationStatusAuthorized -> PermissionStatus.GRANTED
            AVAuthorizationStatusNotDetermined -> PermissionStatus.DENIED
            else -> PermissionStatus.PERMANENTLY_DENIED
        }
    }

    private suspend fun requestAvPermission(mediaType: platform.AVFoundation.AVMediaType): PermissionStatus =
        suspendCancellableCoroutine { cont ->
            AVCaptureDevice.requestAccessForMediaType(mediaType) { granted ->
                cont.resume(if (granted) PermissionStatus.GRANTED else PermissionStatus.PERMANENTLY_DENIED)
            }
        }

    private fun checkPhotosStatus(): PermissionStatus {
        return when (PHPhotoLibrary.authorizationStatus()) {
            PHAuthorizationStatusAuthorized,
            PHAuthorizationStatusLimited,
            -> PermissionStatus.GRANTED

            PHAuthorizationStatusNotDetermined -> PermissionStatus.DENIED
            else -> PermissionStatus.PERMANENTLY_DENIED
        }
    }

    private suspend fun requestPhotosPermission(): PermissionStatus = suspendCancellableCoroutine { cont ->
        PHPhotoLibrary.requestAuthorization { status ->
            val mapped = when (status) {
                PHAuthorizationStatusAuthorized,
                PHAuthorizationStatusLimited,
                -> PermissionStatus.GRANTED

                PHAuthorizationStatusNotDetermined -> PermissionStatus.DENIED
                else -> PermissionStatus.PERMANENTLY_DENIED
            }
            cont.resume(mapped)
        }
    }
}

@Composable
actual fun PermissionHost(permissionManager: PermissionManager) = Unit
