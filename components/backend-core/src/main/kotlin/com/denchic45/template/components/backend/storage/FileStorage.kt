/*
 * @component: file-storage
 * @module: components:backend-core
 * @targets: jvm
 * @requires: kotlinx-coroutines-core, kotlinx-datetime
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.storage

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import java.io.InputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.time.Clock
import kotlin.uuid.Uuid

const val DEFAULT_MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024 // 10 MiB

private val SAFE_EXTENSION_REGEX = Regex("^[a-z0-9]{1,10}$")

data class StoredFile(
    val key: String,
    val contentType: String,
    val sizeBytes: Long,
    val originalFileName: String? = null,
)

class FileValidationException(message: String) : IllegalArgumentException(message)

/**
 * Storage-agnostic abstraction for binary file persistence.
 * Persist only [StoredFile.key] and metadata in the database so implementations
 * (local disk, MinIO, S3) can be swapped via DI without changing domain code.
 */
interface FileStorage {
    suspend fun save(
        key: String,
        content: InputStream,
        contentType: String,
        sizeBytes: Long? = null,
        originalFileName: String? = null,
    ): StoredFile

    suspend fun open(key: String): InputStream?
    suspend fun delete(key: String): Boolean
    suspend fun exists(key: String): Boolean
}

/**
 * Generates a collision-safe logical storage key: `<prefix>/<YYYY>/<MM>/<uuid>[.<ext>]`.
 */
fun generateStorageKey(
    prefix: String,
    originalFileName: String? = null,
    clock: Clock = Clock.System,
): String {
    val cleanPrefix = prefix.trim().trim('/').replace('\\', '/')
    val date = clock.now().toLocalDateTime(TimeZone.UTC).date
    val year = date.year.toString().padStart(4, '0')
    val month = date.month.number.toString().padStart(2, '0')
    val ext = originalFileName
        ?.substringAfterLast('.', missingDelimiterValue = "")
        ?.lowercase()
        ?.takeIf { SAFE_EXTENSION_REGEX.matches(it) }
    val name = if (ext != null) "${Uuid.random()}.$ext" else Uuid.random().toString()
    return if (cleanPrefix.isEmpty()) "$year/$month/$name" else "$cleanPrefix/$year/$month/$name"
}

/**
 * Local filesystem implementation of [FileStorage].
 * Protects against path traversal, streams to a temp file while enforcing [maxSizeBytes],
 * optionally validates [allowedContentTypes], and moves atomically into place.
 */
class LocalFileStorage(
    baseDir: Path,
    private val maxSizeBytes: Long = DEFAULT_MAX_FILE_SIZE_BYTES,
    allowedContentTypes: Set<String> = emptySet(),
) : FileStorage {

    private val rootDir: Path = baseDir.toAbsolutePath().normalize()
    private val allowedTypes: Set<String> = allowedContentTypes.mapTo(mutableSetOf()) { it.lowercase() }

    init {
        Files.createDirectories(rootDir)
    }

    override suspend fun save(
        key: String,
        content: InputStream,
        contentType: String,
        sizeBytes: Long?,
        originalFileName: String?,
    ): StoredFile = withContext(Dispatchers.IO) {
        val normalizedType = contentType.substringBefore(';').trim().lowercase()
        if (allowedTypes.isNotEmpty() && normalizedType !in allowedTypes) {
            throw FileValidationException("Unsupported content type: $normalizedType")
        }
        if (sizeBytes != null && sizeBytes > maxSizeBytes) {
            throw FileValidationException("File exceeds maximum allowed size of $maxSizeBytes bytes")
        }

        val target = resolveSafePath(key)
        Files.createDirectories(target.parent)

        val tempFile = Files.createTempFile(target.parent, ".upload-", ".tmp")
        try {
            var written = 0L
            Files.newOutputStream(tempFile).use { output ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val read = content.read(buffer)
                    if (read < 0) break
                    written += read
                    if (written > maxSizeBytes) {
                        throw FileValidationException("File exceeds maximum allowed size of $maxSizeBytes bytes")
                    }
                    output.write(buffer, 0, read)
                }
            }
            try {
                Files.move(tempFile, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(tempFile, target, StandardCopyOption.REPLACE_EXISTING)
            }
            StoredFile(
                key = key,
                contentType = normalizedType,
                sizeBytes = written,
                originalFileName = originalFileName,
            )
        } catch (t: Throwable) {
            Files.deleteIfExists(tempFile)
            throw t
        }
    }

    override suspend fun open(key: String): InputStream? = withContext(Dispatchers.IO) {
        val target = resolveSafePath(key)
        if (!Files.isRegularFile(target)) return@withContext null
        Files.newInputStream(target)
    }

    override suspend fun delete(key: String): Boolean = withContext(Dispatchers.IO) {
        val target = resolveSafePath(key)
        Files.deleteIfExists(target)
    }

    override suspend fun exists(key: String): Boolean = withContext(Dispatchers.IO) {
        val target = resolveSafePath(key)
        Files.isRegularFile(target)
    }

    private fun resolveSafePath(key: String): Path {
        require(key.isNotBlank()) { "Storage key must not be blank" }
        require('\u0000' !in key) { "Storage key must not contain null byte" }
        val normalizedKey = key.replace('\\', '/')
        require(!normalizedKey.startsWith("/")) { "Storage key must be relative: $key" }
        val resolved = rootDir.resolve(normalizedKey).normalize()
        require(resolved.startsWith(rootDir) && resolved != rootDir) {
            "Path traversal detected for storage key: $key"
        }
        return resolved
    }
}
