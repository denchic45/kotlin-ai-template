package com.denchic45.template.backend.core.util

import arrow.core.raise.Raise
import io.jooby.Context
import io.jooby.FileUpload
import io.jooby.kt.HandlerContext
import java.nio.file.Files
import java.nio.file.Path

const val DEFAULT_MAX_UPLOAD_BYTES = 10L * 1024 * 1024 // 10 MiB

sealed interface UploadError {
    data object MissingFile : UploadError
    data class FileTooLarge(val maxBytes: Long) : UploadError
    data class UnsupportedContentType(
        val contentType: String,
        val allowed: Set<String>,
    ) : UploadError
}

data class UploadedFile(
    val tempFile: Path,
    val originalFileName: String?,
    val contentType: String,
    val sizeBytes: Long,
) : AutoCloseable {
    override fun close() {
        Files.deleteIfExists(tempFile)
    }
}

context(raise: Raise<E>)
fun <E> Context.receiveUploadedFile(
    fieldName: String? = "file",
    maxBytes: Long = DEFAULT_MAX_UPLOAD_BYTES,
    allowedContentTypes: Set<String> = emptySet(),
    onError: (UploadError) -> E,
): UploadedFile {
    val allowedNormalized = allowedContentTypes.mapTo(mutableSetOf()) { it.lowercase() }
    val upload: FileUpload = (if (fieldName != null) {
        files(fieldName).firstOrNull()
    } else {
        files().firstOrNull()
    }) ?: raise.raise(onError(UploadError.MissingFile))

    return upload.use { fileUpload ->
        val contentType = fileUpload.contentType
            ?.substringBefore(';')
            ?.trim()
            ?.lowercase()
            ?.takeIf { it.isNotEmpty() }
            ?: "application/octet-stream"

        if (allowedNormalized.isNotEmpty() && contentType !in allowedNormalized) {
            raise.raise(onError(UploadError.UnsupportedContentType(contentType, allowedNormalized)))
        }

        if (fileUpload.fileSize > maxBytes) {
            raise.raise(onError(UploadError.FileTooLarge(maxBytes)))
        }

        val tempFile = Files.createTempFile("jooby-upload-", ".tmp")
        var written = 0L
        try {
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            fileUpload.stream().use { input ->
                Files.newOutputStream(tempFile).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        if (read == 0) continue
                        written += read
                        if (written > maxBytes) {
                            Files.deleteIfExists(tempFile)
                            raise.raise(onError(UploadError.FileTooLarge(maxBytes)))
                        }
                        output.write(buffer, 0, read)
                    }
                }
            }
        } catch (t: Throwable) {
            Files.deleteIfExists(tempFile)
            throw t
        }

        UploadedFile(
            tempFile = tempFile,
            originalFileName = fileUpload.fileName,
            contentType = contentType,
            sizeBytes = written,
        )
    }
}

context(raise: Raise<E>)
fun <E> HandlerContext.receiveUploadedFile(
    fieldName: String? = "file",
    maxBytes: Long = DEFAULT_MAX_UPLOAD_BYTES,
    allowedContentTypes: Set<String> = emptySet(),
    onError: (UploadError) -> E,
): UploadedFile = ctx.receiveUploadedFile(
    fieldName = fieldName,
    maxBytes = maxBytes,
    allowedContentTypes = allowedContentTypes,
    onError = onError,
)
