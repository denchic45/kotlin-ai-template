package com.denchic45.template.backend.attachment

import com.denchic45.template.api.attachment.model.AttachmentId
import com.denchic45.template.api.attachment.model.AttachmentResponse
import com.denchic45.template.api.attachment.model.AttachmentType
import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.error.AttachmentNotFound
import com.denchic45.template.api.error.BadRequestError
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.backend.core.storage.FileStorage
import com.denchic45.template.backend.core.storage.LocalFileStorage
import com.denchic45.template.backend.core.storage.generateStorageKey
import com.denchic45.template.backend.core.util.UploadError
import com.denchic45.template.backend.core.util.getLong
import com.denchic45.template.backend.core.util.getUuidOrFail
import com.denchic45.template.backend.core.util.receiveUploadedFile
import com.denchic45.template.backend.core.util.routeEither
import com.denchic45.template.backend.plugins.userId
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.openapi.jsonSchema
import io.ktor.server.auth.authenticate
import io.ktor.server.http.content.LocalFileContent
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.openapi.describe
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.ExperimentalKtorApi
import io.ktor.utils.io.jvm.javaio.toByteReadChannel
import org.koin.ktor.ext.inject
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

@OptIn(ExperimentalKtorApi::class)
fun Route.attachmentRoutes() {
    val attachmentRepository by inject<AttachmentRepository>()
    val fileStorage by inject<FileStorage>()

    authenticate {
        route("/notes/{noteId}/attachments") {
            get {
                val noteId = NoteId(call.parameters.getUuidOrFail("noteId"))
                routeEither {
                    attachmentRepository.findByNoteId(userId, noteId).bind()
                }
            }.describe {
                summary = "Получить список вложений заметки"
                tag("Attachments")
                security { requirement("bearerAuth") }
                parameters {
                    path("noteId") {
                        description = "UUID заметки"
                        required = true
                        schema = jsonSchema<String>()
                    }
                }
                responses {
                    HttpStatusCode.OK {
                        description = "Список вложений"
                        schema = jsonSchema<List<AttachmentResponse>>()
                    }
                    HttpStatusCode.Unauthorized { schema = jsonSchema<ApiError>() }
                    HttpStatusCode.NotFound { schema = jsonSchema<ApiError>() }
                }
            }

            post {
                val noteId = NoteId(call.parameters.getUuidOrFail("noteId"))
                val durationMs = call.request.queryParameters.getLong("duration_ms")
                if (durationMs != null && durationMs < 0) {
                    call.respond(HttpStatusCode.BadRequest, BadRequestError("duration_ms must be non-negative"))
                    return@post
                }

                routeEither(status = HttpStatusCode.Created) {
                    attachmentRepository.requireNoteOwned(userId, noteId).bind()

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
                            attachmentRepository.add(
                                userId = userId,
                                noteId = noteId,
                                stored = stored,
                                type = type,
                                durationMs = durationMs.takeIf { type == AttachmentType.AUDIO },
                            ).onLeft {
                                fileStorage.delete(key)
                            }.bind()
                        } catch (t: Throwable) {
                            runCatching { fileStorage.delete(key) }
                            throw t
                        }
                    }
                }
            }.describe {
                summary = "Загрузить вложение к заметке"
                description = "Принимает multipart/form-data с полем file (изображение до 10 MiB или аудио до 25 MiB)."
                tag("Attachments")
                security { requirement("bearerAuth") }
                parameters {
                    path("noteId") {
                        description = "UUID заметки"
                        required = true
                        schema = jsonSchema<String>()
                    }
                    query("duration_ms") {
                        description = "Длительность аудиозаписи в миллисекундах"
                        required = false
                        schema = jsonSchema<Long>()
                    }
                }
                responses {
                    HttpStatusCode.Created {
                        description = "Вложение загружено"
                        schema = jsonSchema<AttachmentResponse>()
                    }
                    HttpStatusCode.BadRequest { schema = jsonSchema<ApiError>() }
                    HttpStatusCode.Unauthorized { schema = jsonSchema<ApiError>() }
                    HttpStatusCode.NotFound { schema = jsonSchema<ApiError>() }
                }
            }
        }

        route("/attachments/{id}") {
            get("/content") {
                val id = AttachmentId(call.parameters.getUuidOrFail("id"))
                val handle = attachmentRepository.findFileForDownload(userId, id).fold(
                    ifLeft = { error ->
                        call.respond(error.httpCode, error)
                        return@get
                    },
                    ifRight = { it },
                )

                val contentType = runCatching { ContentType.parse(handle.mimeType) }
                    .getOrDefault(ContentType.Application.OctetStream)

                if (handle.type == AttachmentType.IMAGE) {
                    call.response.header(HttpHeaders.CacheControl, "private, max-age=86400")
                } else {
                    call.response.header(HttpHeaders.AcceptRanges, "bytes")
                }

                val localPath = (fileStorage as? LocalFileStorage)?.resolveFile(handle.storageKey)
                if (localPath != null) {
                    call.respond(LocalFileContent(localPath.toFile(), contentType))
                    return@get
                }

                val inputStream = fileStorage.open(handle.storageKey)
                if (inputStream == null) {
                    val notFound = AttachmentNotFound(id)
                    call.respond(notFound.httpCode, notFound)
                    return@get
                }

                call.respond(object : OutgoingContent.ReadChannelContent() {
                    override val contentType: ContentType = contentType
                    override val contentLength: Long = handle.sizeBytes
                    override fun readFrom(): ByteReadChannel = inputStream.toByteReadChannel()
                })
            }.describe {
                summary = "Скачать содержимое вложения"
                description = "Проверяет принадлежность userId. Поддерживает HTTP Range (206 Partial Content) для аудио."
                tag("Attachments")
                security { requirement("bearerAuth") }
                parameters {
                    path("id") {
                        description = "UUID вложения"
                        required = true
                        schema = jsonSchema<String>()
                    }
                }
                responses {
                    HttpStatusCode.OK { description = "Содержимое файла" }
                    HttpStatusCode.PartialContent { description = "Часть файла (Range)" }
                    HttpStatusCode.Unauthorized { schema = jsonSchema<ApiError>() }
                    HttpStatusCode.NotFound { schema = jsonSchema<ApiError>() }
                }
            }

            delete {
                val id = AttachmentId(call.parameters.getUuidOrFail("id"))
                routeEither {
                    val storageKey = attachmentRepository.remove(userId, id).bind()
                    runCatching { fileStorage.delete(storageKey) }
                        .onFailure { ex ->
                            log.warn("Failed to delete attachment blob for key={}", storageKey, ex)
                        }
                    Unit
                }
            }.describe {
                summary = "Удалить вложение"
                tag("Attachments")
                security { requirement("bearerAuth") }
                parameters {
                    path("id") {
                        description = "UUID вложения"
                        required = true
                        schema = jsonSchema<String>()
                    }
                }
                responses {
                    HttpStatusCode.NoContent { description = "Вложение удалено" }
                    HttpStatusCode.Unauthorized { schema = jsonSchema<ApiError>() }
                    HttpStatusCode.NotFound { schema = jsonSchema<ApiError>() }
                }
            }
        }
    }
}
