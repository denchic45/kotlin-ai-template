package com.denchic45.template.backend.core.util

import arrow.core.raise.Raise
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.server.request.receiveMultipart
import io.ktor.server.routing.RoutingContext
import io.ktor.utils.io.readAvailable
import java.nio.file.Files
import java.nio.file.Path

const val DEFAULT_MAX_UPLOAD_BYTES = 25L * 1024 * 1024 // 25 MiB
const val DEFAULT_FORM_FIELD_LIMIT_BYTES = 64L * 1024 // 64 KiB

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
suspend fun <E> RoutingContext.receiveUploadedFile(
    fieldName: String? = null,
    maxBytes: Long = DEFAULT_MAX_UPLOAD_BYTES,
    formFieldLimitBytes: Long = maxBytes,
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
