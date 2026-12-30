# Local File Storage (`local-file-storage`)

Cross-platform app-private file storage built on `okio.FileSystem` in `components:client-data` (`com.denchic45.template.components.files`).

## 1. Core Contracts
- **`AppDirectories`**: separates OS-specific storage roots:
  - `filesDir` — persistent app-private files (attachments, offline-first media).
  - `cacheDir` — temporary files (OS may evict under storage pressure).
  - `databasesDir` / `databasePath(name)` — local SQLite / Room database directory.
  - `preferencesDir` / `preferencesPath(name)` — DataStore / preferences directory.
- **`StorageRoot`**: `FILES` | `CACHE`.
- **`LocalFileStorage`** (`OkioLocalFileStorage`):
  - `resolvePath(relativePath, root)`
  - `saveBytes(relativePath, bytes, root)` — **atomic write** via `.<name>.tmp` + `atomicMove` (cleans up `.tmp` on failure).
  - `readBytes(relativePath, root)` — returns `null` when missing.
  - `exists(relativePath, root)`
  - `fileSize(relativePath, root)` — returns `0L` when missing.
  - `deleteFile(relativePath, root)` — returns `true` if deleted.
  - `clearDir(relativeDir = "", root)` — recursively removes children while keeping the root directory intact.

## 2. Platform Directory Mapping

| Directory | Android | JVM / Desktop | iOS |
| :--- | :--- | :--- | :--- |
| `filesDir` | `context.filesDir` | `~/.<appName>/files` | `NSDocumentDirectory` |
| `cacheDir` | `context.cacheDir` | `~/.<appName>/cache` | `NSCachesDirectory` |
| `databasesDir` | `getDatabasePath(...)` parent | `~/.<appName>/databases` | `NSApplicationSupportDirectory` |
| `preferencesDir` | `filesDir/datastore` | `~/.<appName>/preferences` | `NSLibraryDirectory/Preferences` |

## 3. Quick Start (Koin)
```kotlin
// androidMain
single<AppDirectories> { AndroidAppDirectories(androidContext()) }
single<LocalFileStorage> { createLocalFileStorage(androidContext()) }

// jvmMain
single<AppDirectories> { DesktopAppDirectories(appName = "myapp") }
single<LocalFileStorage> { createLocalFileStorage(get()) }

// iosMain
single<AppDirectories> { IosAppDirectories() }
single<LocalFileStorage> { createLocalFileStorage() }
```

## 4. File Lifecycle Rules (`cacheDir` vs `filesDir`)
1. **Capture / pick**: write raw temp files to `cacheDir` (e.g., `camera/`).
2. **Process & persist**: resize/compress images and save atomically into `filesDir` (e.g., `attachments/<id>.jpg`), then **delete** the temp file from `cacheDir`.
3. **Upload (offline-first)**: keep the compressed file in `filesDir` after sync so attachments remain viewable offline with zero network dependency.
4. **Cleanup triggers**:
   - **Cancel** (crop/dialog dismissed) → delete the temp file immediately.
   - **Hard delete** (attachment or parent note `deleteForever`) → delete the DB row inside a transaction, then delete the file from disk **strictly after commit** (see [offline-sync.md](offline-sync.md)).
   - **Logout** → call `storage.clearDir("attachments")` (or clear the whole app-data folder) alongside `database.clearAllTables()` so files never leak across accounts.

## 5. Security & Safety
- `OkioLocalFileStorage` normalizes paths and rejects path traversal (`..` escaping root), absolute paths (`/`, `\`, Windows drive letters), and blank file paths with `IllegalArgumentException`.
- Segment-based prefix verification prevents sibling-prefix bypasses (e.g., `/files_evil`).

## 6. Anti-Patterns
- **Do not** store raw `content://` URIs or `cacheDir` paths in the database as long-term references.
- **Do not** store large binary files as BLOBs inside Room/SQLite — keep metadata in Room and bytes in `LocalFileStorage`.
- **Do not** forget to clear user files on `logout()`.
- **Do not** delete files inside an active DB transaction; delete them after commit so a rolled-back transaction never leaves broken references.
