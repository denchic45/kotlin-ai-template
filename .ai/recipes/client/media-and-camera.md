# Media Picking & Camera Capture (`media-and-camera`)

Architectural guidelines for adding photo picking, file picking, camera capture, and offline-first file attachments in KMP apps without bloating `components:compose` with unnecessary third-party dependencies.

## 1. Decision Matrix

| Use Case | Recommended Approach | Rationale |
| :--- | :--- | :--- |
| Picking photos / videos / documents & saving files | **`FileKit`** (`filekit-dialogs` / `filekit-dialogs-compose`, `FileKitMode.Multiple()` for multi-pick) | Cross-platform native pickers (`PickVisualMedia`, SAF, `PHPickerViewController`, `UIDocumentPickerViewController`, JVM dialogs) and unified `PlatformFile` without rewriting 3 platform backends |
| Simple "take photo & return file" (system camera) | `@component: camera-capture` ([camera-capture.md](../../../components/docs/camera-capture.md)) or `FileKit` camera | Zero heavy SDKs; native camera features (HDR, focus, flash) for free |
| Custom in-app camera UI (QR scanner, AR, burst capture) | **`CameraX`** (Android) + **`AVFoundation`** (iOS) | Never hand-roll preview/capture/lifecycle on top of `Camera2` |
| Runtime permissions | `@component: permissions` ([permissions.md](../../../components/docs/permissions.md)) | Pure-Kotlin ViewModel API + root `PermissionHost` |
| Local persistent / temp file storage | `@component: local-file-storage` ([local-file-storage.md](../../../components/docs/local-file-storage.md)) | Okio-backed atomic writes, `AppDirectories`, path traversal guard |
| Uploading / downloading files over HTTP | `@component: ktor-file-transfer` | `installDefaultResilience()`, `uploadMultipartFile()`, `downloadFileBytes()`, `downloadToStorage()` |

## 2. ViewModel & UI Boundary

- **Keep ViewModels platform-agnostic**: do not pass `Activity`, `Context`, `android.net.Uri`, `java.io.File`, or `UIImage` into ViewModels. Pass a lightweight common model (e.g., `PlatformFile`, or `{ localPath, mimeType, fileName, sizeBytes }`).
- **Request permissions before capture**: invoke `permissionManager.request(AppPermission.Camera)` in the ViewModel before triggering the camera launcher. Handle `DENIED` (inline hint/snackbar) and `PERMANENTLY_DENIED` (`ConfirmDialog` → `permissionManager.openAppSettings()`).
- **Check camera availability on Desktop (JVM)**: expose a capability flag (e.g., `isCameraAvailable: Boolean`) and hide the "Take photo" action when unavailable.
- **Keep `MainActivity` clean**: host any custom `expect`/`actual` launcher via a root Compose host (`PermissionHost`, `CameraCaptureHost`) using `rememberLauncherForActivityResult(...)`.

## 3. Platform Configuration Checklist

### Android
- **Manifest**:
  ```xml
  <uses-permission android:name="android.permission.CAMERA" />
  <uses-feature android:name="android.hardware.camera" android:required="false" />
  ```
- **`FileProvider`** (for `TakePicture`):
  - Register `androidx.core.content.FileProvider` in `AndroidManifest.xml` with `android:exported="false"` and `android:grantUriPermissions="true"`.
  - Add `<cache-path name="camera_photos" path="camera/" />` in `res/xml/file_paths.xml`.
  - Delete temp files from `context.cacheDir/camera/` if cancelled or after copying/uploading.

### iOS
- Add usage descriptions to `Info.plist` for every capability you use:
  - `NSCameraUsageDescription`
  - `NSPhotoLibraryUsageDescription`
  - `NSMicrophoneUsageDescription` (if recording audio/video)

## 4. Processing & Persistence

- **EXIF orientation**: Android camera outputs are frequently rotated via EXIF tags. Respect orientation when decoding, thumbnailing, or re-encoding.
- **Resize & compress before upload/storage**: full camera frames are typically 3–10 MB. Resize to a sensible max dimension (e.g., 1600 px) and compress as JPEG (~80% quality).
- **Copy out of temp storage**: treat picker URIs and camera temp files as ephemeral. Copy into `filesDir` via `LocalFileStorage` and delete the temp file.
- **Attachment sync**: store `{ id, serverId, noteId, type, fileName, mimeType, sizeBytes, localPath, remoteUrl, syncStatus }` locally so images remain viewable offline; preview full-screen with `@component: overlay-image-viewer`.

## 5. Ktor Client File Transfer & Resilience

Use `@component: ktor-file-transfer` (`HttpClientResilience.kt` + `FileTransfer.kt`):
- **Default timeouts & safe retries**: call `installDefaultResilience()` on your `HttpClient` to install `HttpTimeout` (`30s` request/socket, `10s` connect) and `HttpRequestRetry` restricted **only to idempotent `GET` / `HEAD`** (`429`, `502`, `503`, `504`, `IOException`, `HttpRequestTimeoutException`). Never auto-retry `POST` blindly.
- **Per-request timeouts & progress**: `uploadMultipartFile(...)` (`ByteArray` or streaming `InputProvider`), `downloadFileBytes(...)`, and `downloadToStorage(...)` override timeouts per request (`120s` default) and expose `onProgress(bytesTransferred, totalBytes)`.
- **Errors**: all helpers catch non-cancellation failures and return `RequestResult<T>` (`DataFailure`).

## 6. Authenticated Coil 3 for Private `remoteUrl`

When attachment download endpoints require `Authorization: Bearer <token>`, configure Coil 3 once at the Compose root to reuse your authenticated Ktor `HttpClient`:

```kotlin
val httpClient: HttpClient = koinInject()
setSingletonImageLoaderFactory { context ->
    ImageLoader.Builder(context)
        .components {
            add(KtorNetworkFetcherFactory(httpClient = { httpClient }))
        }
        .build()
}
```

Display `localPath` (`file://...`) first when available for instant offline rendering, falling back to `${apiBaseUrl}${remoteUrl}`.

## 7. Offline-First Attachment Queue

See [components/docs/offline-sync.md](../../../components/docs/offline-sync.md) for the DAG sync engine details:
- **Parent dependency**: enqueue attachment `CREATE` with `dependsOn = parentHandler.dependency(parentId)`. If the parent has not yet received a `serverId`, return a transient error (HTTP `503`) so the upload stays queued until the parent syncs.
- **Soft-delete vs hard-delete**: set `cascadeCancelChildrenOnDelete = false` on entities moved to a Trash bin; call `syncManager.cancelEntityAndChildren(...)` on permanent deletion.
- **Post-commit file cleanup**: delete DB rows in `onCascadeDeleteLocal(id)` (inside the transaction) and delete local files in `onCascadeCleanup(id, content)` (**after** commit).
- **Permanent `4xx` failure**: parent `CREATE` failure marks parent and queued children `SYNC_FAILED` without deleting local rows or files. Surface a status badge and let the user retry via `handler.retry(...)`.
- **Logout cleanup**: clear local attachment files alongside `database.clearAllTables()` inside your logout flow.
- **Duplicate upload risk**: if the app is killed between the server returning HTTP `201` and Room committing `SYNCED`, the queued upload will retry. Use a client-generated `Idempotency-Key` / client UUID on the backend when strict de-duplication is required.

## 8. Anti-Patterns

- **Do not** request `READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE` just to pick a photo — Android Photo Picker (`PickVisualMedia`) and iOS `PHPickerViewController` work without storage permissions.
- **Do not** persist raw `content://` URIs or `cacheDir` paths in the database as long-term references; temporary permissions expire and caches get evicted.
- **Do not** enable `HttpRequestRetry` on `POST` / multipart uploads without server-side idempotency.
- **Do not** pull a third-party KMP camera SDK just to open the system camera — check compatibility with the repo's Kotlin/CMP/AGP versions first.
- **Do not** forget `android:required="false"` on `<uses-feature android:name="android.hardware.camera" />`, which blocks installation on devices without a camera.
- **Do not** delete local attachment files inside an open DB transaction or forget to clear them on `logout()`.
- **Do not** keep `GlobalScope` or uncancelled coroutines around capture callbacks; launch from `viewModelScope` (and execute durable uploads in `SyncManager`'s `ApplicationScope`).
