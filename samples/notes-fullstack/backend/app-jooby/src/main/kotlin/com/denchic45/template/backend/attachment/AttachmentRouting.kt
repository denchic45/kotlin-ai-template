package com.denchic45.template.backend.attachment

import com.denchic45.template.api.attachment.model.AttachmentId
import com.denchic45.template.api.attachment.model.AttachmentType
import com.denchic45.template.api.error.AttachmentNotFound
import com.denchic45.template.api.error.BadRequestError
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.backend.auth.jwt.authenticated
import com.denchic45.template.backend.auth.jwt.userId
import com.denchic45.template.backend.core.di.inject
import com.denchic45.template.backend.core.storage.FileStorage
import com.denchic45.template.backend.core.storage.generateStorageKey
import com.denchic45.template.backend.core.util.UploadError
import com.denchic45.template.backend.core.util.receiveUploadedFile
import com.denchic45.template.backend.core.util.respond
import com.denchic45.template.backend.core.util.routeEither
import com.denchic45.template.backend.core.util.uuidValue
import io.jooby.ByteRange
import io.jooby.StatusCode
import io.jooby.kt.Kooby
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import java.nio.file.Files

const val MAX_IMAGE_SIZE_BYTES = 10L * 1024 * 1024 // 10 MiB
const val MAX_AUDIO_SIZE_BYTES = 25L * 1024 * 1024 // 25 MiB

val SUPPORTED_IMAGE_MIME_TYPES = setOf(
    "image/jpeg",
    "image/png",
    "image/webp",
)

val SUPPORTED_AUDIO_MIME_TYPES = setOf(
    "audio/mp4",
    "audio/mpeg",
    "audio/ogg",
    "audio/wav",
)

val SUPPORTED_ATTACHMENT_MIME_TYPES = SUPPORTED_IMAGE_MIME_TYPES + SUPPORTED_AUDIO_MIME_TYPES

private val log = LoggerFactory.getLogger("AttachmentRouting")

/**
 * Registers authenticated note attachment endpoints (OpenAPI metadata extracted by `io.jooby.openAPI` when enabled):
 * - `GET /notes/{noteId}/attachments` — list attachments belonging to the caller's note.
 * - `POST /notes/{noteId}/attachments` — multipart upload (`file` field, optional `duration_ms` query param).
 * - `GET /attachments/{id}/content` — download/stream attachment with `userId` ownership check,
 *   `Cache-Control` for images, and HTTP `Range` (`206 Partial Content`) support for audio.
 * - `DELETE /attachments/{id}` — remove DB row and delete stored blob after commit (`204 No Content`).
 */
fun Kooby.attachmentRoutes() {
    val attachmentRepository by inject<AttachmentRepository>()
    val fileStorage by inject<FileStorage>()

    authenticated {
        get("/notes/{noteId}/attachments") {
            val noteId = NoteId(ctx.path("noteId").uuidValue())
            routeEither {
                attachmentRepository.findByNoteId(ctx.userId, noteId).bind()
            }
        }

        post("/notes/{noteId}/attachments") {
            val noteId = NoteId(ctx.path("noteId").uuidValue())
            val durationRaw = ctx.query("duration_ms").valueOrNull()
            val durationMs = if (durationRaw != null) {
                val parsed = durationRaw.toLongOrNull()
                if (parsed == null || parsed < 0) {
                    with(ctx) { BadRequestError("duration_ms must be a non-negative integer").respond() }
                    return@post ctx
                }
                parsed
            } else {
                null
            }

            routeEither(successStatus = StatusCode.CREATED) {
                attachmentRepository.requireNoteOwned(ctx.userId, noteId).bind()

                receiveUploadedFile(
                    fieldName = "file",
                    maxBytes = MAX_AUDIO_SIZE_BYTES,
                    allowedContentTypes = SUPPORTED_ATTACHMENT_MIME_TYPES,
                    onError = { err ->
                        when (err) {
                            UploadError.MissingFile -> BadRequestError("File part 'file' is required")
                            is UploadError.FileTooLarge -> BadRequestError("File exceeds ${err.maxBytes} bytes")
                            is UploadError.UnsupportedContentType ->
                                BadRequestError("Unsupported content type: ${err.contentType}")
                        }
                    },
                ).use { uploaded ->
                    val type = if (uploaded.contentType in SUPPORTED_IMAGE_MIME_TYPES) {
                        AttachmentType.IMAGE
                    } else {
                        AttachmentType.AUDIO
                    }
                    if (type == AttachmentType.IMAGE && uploaded.sizeBytes > MAX_IMAGE_SIZE_BYTES) {
                        raise(BadRequestError("Image exceeds $MAX_IMAGE_SIZE_BYTES bytes"))
                    }

                    val key = generateStorageKey("notes/${noteId.value}", uploaded.originalFileName)
                    val stored = runBlocking {
                        Files.newInputStream(uploaded.tempFile).use { stream ->
                            fileStorage.save(
                                key = key,
                                content = stream,
                                contentType = uploaded.contentType,
                                sizeBytes = uploaded.sizeBytes,
                                originalFileName = uploaded.originalFileName,
                            )
                        }
                    }

                    try {
                        attachmentRepository.add(
                            userId = ctx.userId,
                            noteId = noteId,
                            stored = stored,
                            type = type,
                            durationMs = durationMs.takeIf { type == AttachmentType.AUDIO },
                        ).onLeft {
                            runBlocking { runCatching { fileStorage.delete(key) } }
                        }.bind()
                    } catch (t: Throwable) {
                        runBlocking { runCatching { fileStorage.delete(key) } }
                        throw t
                    }
                }
            }
        }

        get("/attachments/{id}/content") {
            val id = AttachmentId(ctx.path("id").uuidValue())
            val handle = attachmentRepository.findFileForDownload(ctx.userId, id).fold(
                ifLeft = { error ->
                    with(ctx) { error.respond() }
                    return@get ctx
                },
                ifRight = { it },
            )

            val stream = runBlocking { fileStorage.open(handle.storageKey) }
            if (stream == null) {
                with(ctx) { AttachmentNotFound(id).respond() }
                return@get ctx
            }

            ctx.setResponseType(handle.mimeType)
            if (handle.type == AttachmentType.IMAGE) {
                ctx.setResponseHeader("Cache-Control", "private, max-age=86400")
            } else {
                ctx.setResponseHeader("Accept-Ranges", "bytes")
            }

            val rangeHeader = ctx.header("Range").valueOrNull()
            if (rangeHeader != null) {
                val range = ByteRange.parse(rangeHeader, handle.sizeBytes).apply(ctx)
                if (range.statusCode == StatusCode.REQUESTED_RANGE_NOT_SATISFIABLE) {
                    stream.close()
                    ctx.send(StatusCode.REQUESTED_RANGE_NOT_SATISFIABLE)
                } else {
                    ctx.send(range.apply(stream))
                }
            } else {
                ctx.setResponseLength(handle.sizeBytes).send(stream)
            }
        }

        delete("/attachments/{id}") {
            val id = AttachmentId(ctx.path("id").uuidValue())
            routeEither {
                val storageKey = attachmentRepository.remove(ctx.userId, id).bind()
                runBlocking {
                    runCatching { fileStorage.delete(storageKey) }
                        .onFailure { ex ->
                            log.warn("Failed to delete attachment blob for key={}", storageKey, ex)
                        }
                }
                Unit
            }
        }
    }
}
