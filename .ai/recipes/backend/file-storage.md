# Recipe: Backend File Storage & Multipart Upload

Storage-agnostic binary file persistence (`FileStorage`) paired with streaming `multipart/form-data` ingestion in Ktor.

## 1. Core Design Rules
1. **Store only the logical `key` and metadata in the database** (`storage_key`, `content_type`, `size_bytes`, `original_file_name`) — never absolute filesystem paths or hardcoded public URLs.
2. **Generate keys on the server** with `generateStorageKey(prefix, originalFileName)` → `<prefix>/<YYYY>/<MM>/<uuid>[.<ext>]`. Never trust client-supplied filenames as paths.
3. **Stream uploads to disk/storage** — never buffer whole uploaded files into a `ByteArray` in memory.
4. **Always clean up temp files** — consume `UploadedFile` inside `.use { ... }`.

## 2. `FileStorage` Abstraction (`components:backend-core`)
- Interface methods: `save(...)`, `open(key)`, `delete(key)`, `exists(key)`.
- Default implementation: `LocalFileStorage(baseDir, maxSizeBytes, allowedContentTypes)`:
  - Guards against path traversal (`normalize` + `startsWith(rootDir)`).
  - Streams to a temporary file while enforcing `maxSizeBytes`.
  - Atomically moves the completed file into place (`ATOMIC_MOVE` with `REPLACE_EXISTING` fallback).
- Swapping to **S3 / MinIO** later requires only a new `FileStorage` implementation bound in Koin (`PutObject`, `GetObject`, `DeleteObject`, `HeadObject`); repositories and services stay unchanged.

## 3. Receiving Uploads in Ktor (`ktor-multipart`)
```kotlin
post("/attachments") {
    routeEither {
        receiveUploadedFile(
            fieldName = "file",
            maxBytes = 10L * 1024 * 1024,
            allowedContentTypes = setOf("image/jpeg", "image/png", "application/pdf"),
            onError = { err ->
                when (err) {
                    UploadError.MissingFile -> BadRequestError("File part is required")
                    is UploadError.FileTooLarge -> BadRequestError("File exceeds ${err.maxBytes} bytes")
                    is UploadError.UnsupportedContentType -> BadRequestError("Unsupported type: ${err.contentType}")
                }
            },
        ).use { uploaded ->
            val key = generateStorageKey("attachments", uploaded.originalFileName)
            val stored = Files.newInputStream(uploaded.tempFile).use { stream ->
                fileStorage.save(
                    key = key,
                    content = stream,
                    contentType = uploaded.contentType,
                    sizeBytes = uploaded.sizeBytes,
                    originalFileName = uploaded.originalFileName,
                )
            }
            try {
                attachmentRepository.add(userId, stored)
            } catch (t: Throwable) {
                fileStorage.delete(key) // compensate orphan file on DB failure
                throw t
            }
        }
    }
}
```
> **Note (`formFieldLimitBytes`):** `receiveUploadedFile` separates `formFieldLimitBytes` (default `64 KiB`, for text form fields) from `maxBytes` (for streamed file content) so small file limits never reject normal text fields.

### Receiving Uploads in Jooby (`jooby-multipart`)
```kotlin
post("/attachments") {
    routeEither(successStatus = StatusCode.CREATED) {
        receiveUploadedFile(
            fieldName = "file",
            maxBytes = 10L * 1024 * 1024,
            allowedContentTypes = setOf("image/jpeg", "image/png", "audio/mp4"),
            onError = { err ->
                when (err) {
                    UploadError.MissingFile -> BadRequestError("File part is required")
                    is UploadError.FileTooLarge -> BadRequestError("File exceeds ${err.maxBytes} bytes")
                    is UploadError.UnsupportedContentType -> BadRequestError("Unsupported type: ${err.contentType}")
                }
            },
        ).use { uploaded ->
            val key = generateStorageKey("attachments", uploaded.originalFileName)
            val stored = runBlocking {
                Files.newInputStream(uploaded.tempFile).use { stream ->
                    fileStorage.save(key, stream, uploaded.contentType, uploaded.sizeBytes, uploaded.originalFileName)
                }
            }
            attachmentRepository.add(ctx.userId, stored)
        }
    }
}
```
For HTTP `Range` streaming on downloads in Jooby, use `ByteRange.parse(rangeHeader, sizeBytes).apply(ctx)` and `ctx.send(range.apply(stream))`.

## 4. Database Consistency
- **On upload:** save binary to `FileStorage` → insert DB row → if DB insert fails, call `fileStorage.delete(key)` as compensation.
- **On delete:** delete (or soft-delete) DB row in a transaction → after commit, delete the object from `FileStorage` (log failures for periodic cleanup).

## 5. Scaling to Large Files (Future Extension)
For large videos/archives in production, consider direct **S3/MinIO presigned PUT URLs** so binary traffic bypasses the API server:
1. `POST /files/upload-url` → verify auth, create pending DB row, return presigned URL.
2. Client uploads directly to S3/MinIO.
3. `POST /files/{id}/complete` → verify object exists (`HeadObject`) and finalize DB row.

## 6. Components & References
- Storage abstraction: `file-storage` — [components/INDEX.md](../../../components/INDEX.md)
- Ktor multipart helper: `ktor-multipart` — [components/INDEX.md](../../../components/INDEX.md)
- Jooby multipart helper: `jooby-multipart` — [components/INDEX.md](../../../components/INDEX.md)
- Error handling: [error-handling.md](../universal/error-handling.md)
