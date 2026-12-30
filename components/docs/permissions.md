# Runtime Permissions (`permissions`)

Cross-platform runtime permission layer in `components:compose` with a pure-Kotlin ViewModel API and Compose-hosted platform launchers (`PermissionHost`).

## 1. Architecture & Core Types

```text
commonMain
  ├── AppPermission (sealed interface)   — typed permission descriptors
  ├── PermissionStatus (enum)            — GRANTED | DENIED | PERMANENTLY_DENIED
  ├── PermissionManager (interface)      — checkStatus / request / openAppSettings
  └── PermissionHost (@Composable expect)

androidMain
  ├── AndroidPermissionManager           — Mutex + CompletableDeferred + SDK mapping
  └── PermissionHost.android.kt          — rememberLauncherForActivityResult + DisposableEffect

jvmMain
  └── PermissionHost.jvm.kt              — DesktopPermissionManager (no-op GRANTED)

iosMain
  └── PermissionHost.ios.kt              — IosPermissionManager (AVFoundation, Photos, UserNotifications)
```

### Why `sealed interface AppPermission` (not `enum class`)
- Supports parameterized permissions such as `data class Location(val background: Boolean = false)` without combinatorial enum bloat.
- Preserves exhaustive `when` checking across all platform implementations when adding a new permission type.

### Why `PermissionHost` instead of hooking `MainActivity`
- Keeps `MainActivity` free of permission boilerplate and request codes.
- Uses `ActivityResultContracts.RequestMultiplePermissions()` via `rememberLauncherForActivityResult(...)` and resolves the host `Activity` with `tailrec fun Context.findActivity()`.
- `AndroidPermissionManager` keeps a `WeakReference<Activity>` to prevent Activity leaks and clears references in `onDispose`.

## 2. Quick Start

### DI Registration (Koin)
Register `PermissionManager` as a `single` in each platform module:

```kotlin
// androidMain
val platformModule = module {
    single<PermissionManager> { AndroidPermissionManager(androidContext()) }
}

// jvmMain
val platformModule = module {
    single<PermissionManager> { DesktopPermissionManager() }
}

// iosMain
val platformModule = module {
    single<PermissionManager> { IosPermissionManager() }
}
```

### Compose Root
Mount `PermissionHost` **once** at the root of the Compose hierarchy:

```kotlin
@Composable
fun App(permissionManager: PermissionManager = koinInject()) {
    PermissionHost(permissionManager)

    AppTheme {
        // NavDisplay / screens
    }
}
```

### `AndroidManifest.xml`
Declare every permission the app can request (runtime requests fail silently if omitted):

```xml
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
<uses-permission android:name="android.permission.CAMERA" />
<uses-permission android:name="android.permission.RECORD_AUDIO" />
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
<uses-permission android:name="android.permission.READ_MEDIA_VIDEO" />
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" android:maxSdkVersion="32" />
```

## 3. ViewModel & UI Patterns

### Requesting a Permission Before an Action
```kotlin
class NoteEditorViewModel(
    private val permissionManager: PermissionManager,
) : ViewModel() {

    private val _showSettingsDialog = MutableStateFlow(false)
    val showSettingsDialog: StateFlow<Boolean> = _showSettingsDialog.asStateFlow()

    fun onRecordAudioClick() {
        viewModelScope.launch {
            when (permissionManager.request(AppPermission.RecordAudio)) {
                PermissionStatus.GRANTED -> startAudioRecording()
                PermissionStatus.DENIED -> showRationaleHint()
                PermissionStatus.PERMANENTLY_DENIED -> _showSettingsDialog.value = true
            }
        }
    }

    fun onOpenSettingsConfirm() {
        _showSettingsDialog.value = false
        permissionManager.openAppSettings()
    }

    fun onOpenSettingsDismiss() {
        _showSettingsDialog.value = false
    }
}
```

In Compose, pair `PERMANENTLY_DENIED` with `ConfirmDialog`:

```kotlin
if (showSettingsDialog) {
    ConfirmDialog(
        title = stringResource(Res.string.permission_required_title),
        message = stringResource(Res.string.permission_go_to_settings_message),
        onConfirm = viewModel::onOpenSettingsConfirm,
        onDismiss = viewModel::onOpenSettingsDismiss,
    )
}
```

### Checking Status Without Prompting (e.g., Settings Screen)
```kotlin
fun refreshNotificationStatus() {
    viewModelScope.launch {
        val granted = permissionManager.checkStatus(AppPermission.Notifications) == PermissionStatus.GRANTED
        _state.update { it.copy(notificationsGranted = granted) }
    }
}
```

## 4. Platform Behavior & Mapping

| `AppPermission` | Android | iOS | JVM / Desktop |
| :--- | :--- | :--- | :--- |
| `Notifications` | API 33+: `POST_NOTIFICATIONS`; <33: auto `GRANTED` | `UNUserNotificationCenter` | `GRANTED` |
| `Camera` | `CAMERA` | `AVCaptureDevice` (`AVMediaTypeVideo`) | `GRANTED` |
| `RecordAudio` | `RECORD_AUDIO` | `AVCaptureDevice` (`AVMediaTypeAudio`) | `GRANTED` |
| `ReadImages` | API 33+: `READ_MEDIA_IMAGES`; <33: `READ_EXTERNAL_STORAGE` | `PHPhotoLibrary` (full & limited → `GRANTED`) | `GRANTED` |
| `ReadVideo` | API 33+: `READ_MEDIA_VIDEO`; <33: `READ_EXTERNAL_STORAGE` | `PHPhotoLibrary` (full & limited → `GRANTED`) | `GRANTED` |
| `Contacts` | `READ_CONTACTS` | Stub (`DENIED`) | `GRANTED` |
| `Location(false)` | `ACCESS_FINE_LOCATION` or `ACCESS_COARSE_LOCATION` | Stub (`DENIED`) | `GRANTED` |
| `Location(true)` | API 30+: two-step (foreground first, then `ACCESS_BACKGROUND_LOCATION`); API 29: combined; <29: foreground | Stub (`DENIED`) | `GRANTED` |
| `Bluetooth` | API 31+: `BLUETOOTH_SCAN` + `BLUETOOTH_CONNECT`; <31: `ACCESS_FINE_LOCATION` | Stub (`DENIED`) | `GRANTED` |

### Key Implementation Details
- **Two-step background location (Android 11+)**: Android ignores or immediately denies combined foreground+background requests on API 30+. `AndroidPermissionManager.request(AppPermission.Location(background = true))` requests foreground location first and only prompts for `ACCESS_BACKGROUND_LOCATION` once foreground access is granted.
- **Request serialization**: `AndroidPermissionManager` wraps `request()` in a `Mutex`, so overlapping calls wait instead of overwriting `pendingDeferred`.
- **Re-checked status**: After the launcher callback completes, `request()` calls `checkStatus(permission)` to reflect actual OS state (important for coarse-only location and partial grants).

## 5. Architectural Nuances

1. **Android `shouldShowRequestPermissionRationale()` ambiguity**:
   On Android, `ActivityCompat.shouldShowRequestPermissionRationale()` returns `false` both **before the very first request** and **after permanent denial** ("Don't ask again" / denied twice).
   - **Rule**: Drive the "Open Settings" dialog strictly from the result of `request()`, **not** from `checkStatus()` alone. Use `checkStatus()` only for boolean UI checks (`== GRANTED`).
2. **Launcher attachment lifecycle**:
   `PermissionHost` attaches/detaches in `DisposableEffect`. If `request()` is called while no `PermissionHost` is mounted (e.g., from a background worker or before composition), `launcher` is `null`, so `requestManifestPermissions()` returns an empty map and `request()` falls back to `checkStatus()`.
3. **Configuration changes**:
   `pendingDeferred` is intentionally **not** cancelled in `detach()` so a permission dialog surviving an Activity pause/recreation can still deliver its result via `onPermissionsResult()` once reattached.
4. **Notification permission timing**:
   Prefer requesting `AppPermission.Notifications` contextually (when the user creates a reminder or enables a notification toggle) rather than on first app launch.

## 6. Anti-Patterns

- **Do not** mount `PermissionHost` on multiple child screens simultaneously — navigating away from one triggers `onDispose` and calls `detach()`, breaking requests from sibling or parent screens.
- **Do not** show an "Open App Settings" dialog purely because `checkStatus()` returned `PERMANENTLY_DENIED` before the user was ever prompted.
- **Do not** pass `Activity`, `Context`, or `rememberLauncherForActivityResult` into ViewModels — keep ViewModels dependent only on `PermissionManager`.
- **Do not** use `GlobalScope` or fire-and-forget calls for `request()`; invoke it from `viewModelScope` or a lifecycle-aware scope.
- **Do not** forget corresponding `AndroidManifest.xml` declarations (or iOS `Info.plist` usage descriptions such as `NSCameraUsageDescription`, `NSMicrophoneUsageDescription`, `NSPhotoLibraryUsageDescription`).
- **Do not** request `Location(background = true)` at startup without first explaining why background access is needed.

## 7. Adding a New Permission Type

1. Add a subtype (`data object` or `data class`) to `AppPermission` in `PermissionManager.kt`.
2. Handle it in `AndroidPermissionManager.toManifestPermissions()` (with `Build.VERSION.SDK_INT` guards where required) and declare it in `AndroidManifest.xml`.
3. Handle it in `IosPermissionManager.checkStatus()` and `request()` (and document required `Info.plist` keys).
4. Exhaustive `when` in `commonMain`/`androidMain`/`iosMain` will flag any missed branch at compile time.
