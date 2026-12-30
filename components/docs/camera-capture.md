# System Camera Capture (`camera-capture`)

Lightweight cross-platform system camera capture layer in `components:compose` (`com.denchic45.template.components.compose.camera`) with zero extra third-party dependencies.

## 1. Architecture & Core Types

```text
commonMain
  ├── CapturedPhoto(path, mimeType)      — temp file path returned by system camera
  ├── CameraCaptureManager (interface)   — isAvailable + suspend takePhoto()
  └── CameraCaptureHost (@Composable expect)

androidMain
  ├── AndroidCameraCaptureManager        — FileProvider + cacheDir/camera/ + Mutex + CompletableDeferred
  └── CameraCaptureHost.android.kt       — rememberLauncherForActivityResult(TakePicture())

jvmMain
  └── CameraCaptureHost.jvm.kt           — DesktopCameraCaptureManager (isAvailable = false)

iosMain
  └── CameraCaptureHost.ios.kt           — IosCameraCaptureManager (UIImagePickerController)
```

- Uses the OS camera app (`ActivityResultContracts.TakePicture` on Android, `UIImagePickerController` on iOS) instead of pulling a custom CameraX/KMP SDK.
- Keeps `MainActivity` free of request codes and launcher state.

## 2. Quick Start

### DI Registration (Koin)
```kotlin
// androidMain
single<CameraCaptureManager> { AndroidCameraCaptureManager(androidContext()) }

// jvmMain
single<CameraCaptureManager> { DesktopCameraCaptureManager() }

// iosMain
single<CameraCaptureManager> { IosCameraCaptureManager() }
```

### Compose Root
Mount `CameraCaptureHost` **once** at the root of the Compose tree (next to `PermissionHost`):

```kotlin
@Composable
fun App(
    permissionManager: PermissionManager = koinInject(),
    cameraCaptureManager: CameraCaptureManager = koinInject(),
) {
    PermissionHost(permissionManager)
    CameraCaptureHost(cameraCaptureManager)
    // ...
}
```

### Android Manifest & `FileProvider`
```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-feature android:name="android.hardware.camera" android:required="false" />

<application>
    <provider
        android:name="androidx.core.content.FileProvider"
        android:authorities="${applicationId}.fileprovider"
        android:exported="false"
        android:grantUriPermissions="true">
        <meta-data
            android:name="android.support.FILE_PROVIDER_PATHS"
            android:resource="@xml/file_paths" />
    </provider>
</application>
```

`res/xml/file_paths.xml`:
```xml
<?xml version="1.0" encoding="utf-8"?>
<paths>
    <cache-path name="camera_photos" path="camera/" />
</paths>
```

### iOS `Info.plist`
Add `NSCameraUsageDescription`.

## 3. ViewModel Usage (with `permissions`)

Always request `AppPermission.Camera` via `@component: permissions` **before** calling `takePhoto()`:

```kotlin
fun onTakePhotoClick() {
    viewModelScope.launch {
        when (permissionManager.request(AppPermission.Camera)) {
            PermissionStatus.GRANTED -> {
                val photo = cameraCaptureManager.takePhoto() ?: return@launch
                // Compress & move temp file from cacheDir to filesDir, then enqueue upload
                handleCapturedPhoto(photo.path)
            }
            PermissionStatus.DENIED -> showDeniedHint()
            PermissionStatus.PERMANENTLY_DENIED -> showOpenSettingsDialog()
        }
    }
}
```

Hide or disable the "Take photo" action in UI when `!cameraCaptureManager.isAvailable` (e.g., on Desktop JVM or iOS Simulator).

## 4. Platform Behavior

| Platform | `isAvailable` | Storage location of captured file | Cancellation |
| :--- | :--- | :--- | :--- |
| Android | `PackageManager.FEATURE_CAMERA_ANY` | `context.cacheDir/camera/photo_<ts>.jpg` | Temp file deleted automatically, returns `null` |
| iOS | `UIImagePickerController.isSourceTypeAvailable(Camera)` | `NSTemporaryDirectory()/photo_<ts>.jpg` | Returns `null` |
| JVM / Desktop | `false` | — | Returns `null` |

## 5. Architectural Nuances
- **Temp file ownership**: once `takePhoto()` returns a non-null `CapturedPhoto`, the caller owns the temp file — compress and copy it into `filesDir` (see [local-file-storage.md](local-file-storage.md)), then **delete** the temp file (also on crop cancellation or failure).
- **Configuration changes**: `AndroidCameraCaptureManager` intentionally does **not** cancel `pendingDeferred` inside `detach()` so a photo taken while the Activity was recreated can still deliver its result once reattached.
- **Request serialization**: `takePhoto()` uses a `Mutex` so overlapping taps never overwrite `pendingDeferred`.
- **Single host**: mount `CameraCaptureHost` once at the root; mounting it on child screens lets `onDispose` detach the launcher unexpectedly.

## 6. Anti-Patterns
- **Do not** omit `android:required="false"` on `<uses-feature android:name="android.hardware.camera" />` (blocks installs on devices without a camera).
- **Do not** persist the returned `cacheDir` / `NSTemporaryDirectory()` path in the database as a permanent attachment reference.
- **Do not** skip checking `AppPermission.Camera` before calling `takePhoto()`.
- **Do not** mount multiple `CameraCaptureHost` composables simultaneously.
