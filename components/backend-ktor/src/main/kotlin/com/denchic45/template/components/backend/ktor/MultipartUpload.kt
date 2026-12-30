/*
 * @component: ktor-multipart
 * @module: components:backend-ktor
 * @targets: jvm
 * @requires: ktor-server-core, arrow-core
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.ktor

import arrow.core.raise.Raise
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.server.request.receiveMultipart
import io.ktor.server.routing.RoutingContext
import io.ktor.utils.io.readAvailable
import java.nio.file.Files
import java.nio.file.Path

const val DEFAULT_MAX_UPLOAD_BYTES = 10L * 1024 * 1024 // 10 MiB
const val DEFAULT_FORM_FIELD_LIMIT_BYTES = 64L * 1024 // 64 KiB

sealed interface UploadError {
    data object MissingFile : UploadError
    data class FileTooLarge(val maxBytes: Long) : UploadError
    data class UnsupportedContentType(
        val contentType: String,
        val allowed: Set<String>,
    ) : UploadError
}

/**
 * Uploaded file streamed into a temporary file on disk.
 * Always consume inside `.use { ... }` so [tempFile] is deleted automatically.
 */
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

/**
 * Receives a single file part from `multipart/form-data` by streaming it into a temp file,
 * validating [allowedContentTypes] and [maxBytes] on the fly.
 * Cleans up the temp file automatically if validation fails.
 */
context(raise: Raise<E>)
suspend fun <E> RoutingContext.receiveUploadedFile(
    fieldName: String? = null,
    maxBytes: Long = DEFAULT_MAX_UPLOAD_BYTES,
    formFieldLimitBytes: Long = DEFAULT_FORM_FIELD_LIMIT_BYTES,
    allowedContentTypes: Set<String> = emptySet(),
    onError: (UploadError) -> E,
): UploadedFile {
    val allowedNormalized = allowedContentTypes.mapTo(mutableSetOf()) { it.lowercase() }
    val multipart = call.receiveMultipart(formFieldLimit = formFieldLimitBytes)

    var result: UploadedFile? = null
    var uploadError: UploadError? = null

    multipart.forEachPart { part ->
        try {
            if (result != null || uploadError != null) return@forEachPart
            if (part !is PartData.FileItem) return@forEachPart
            if (fieldName != null && part.name != fieldName) return@forEachPart

            val contentType = part.contentType?.withoutParameters()?.toString()?.lowercase()
                ?: "application/octet-stream"
            if (allowedNormalized.isNotEmpty() && contentType !in allowedNormalized) {
                uploadError = UploadError.UnsupportedContentType(contentType, allowedNormalized)
                return@forEachPart
            }

            val tempFile = Files.createTempFile("ktor-upload-", ".tmp")
            var written = 0L
            try {
                val channel = part.provider()
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                Files.newOutputStream(tempFile).use { output ->
                    while (true) {
                        val read = channel.readAvailable(buffer)
                        if (read < 0) break
                        if (read == 0) continue
                        written += read
                        if (written > maxBytes) {
                            uploadError = UploadError.FileTooLarge(maxBytes)
                            break
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } catch (t: Throwable) {
                Files.deleteIfExists(tempFile)
                throw t
            }

            if (uploadError != null) {
                Files.deleteIfExists(tempFile)
                return@forEachPart
            }

            result = UploadedFile(
                tempFile = tempFile,
                originalFileName = part.originalFileName,
                contentType = contentType,
                sizeBytes = written,
            )
        } finally {
            part.release()
        }
    }

    uploadError?.let { raise.raise(onError(it)) }
    return result ?: raise.raise(onError(UploadError.MissingFile))
}
