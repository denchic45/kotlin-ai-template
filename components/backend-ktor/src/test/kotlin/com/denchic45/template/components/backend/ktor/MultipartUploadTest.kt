package com.denchic45.template.components.backend.ktor

import arrow.core.raise.either
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respondText
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class MultipartUploadTest {

    @Test
    fun receivesValidFileAndDeletesTempFileOnClose() = testApplication {
        var capturedTempFile: Path? = null

        application {
            routing {
                post("/upload") {
                    either<UploadError, String> {
                        receiveUploadedFile(
                            fieldName = "file",
                            maxBytes = 1024,
                            allowedContentTypes = setOf("text/plain"),
                            onError = { it },
                        ).use { uploaded ->
                            capturedTempFile = uploaded.tempFile
                            val content = Files.readString(uploaded.tempFile)
                            "${uploaded.originalFileName}|${uploaded.contentType}|${uploaded.sizeBytes}|$content"
                        }
                    }.fold(
                        ifLeft = { call.respondText(it.toString(), status = HttpStatusCode.BadRequest) },
                        ifRight = { call.respondText(it, status = HttpStatusCode.OK) },
                    )
                }
            }
        }

        val response = client.submitFormWithBinaryData(
            url = "/upload",
            formData = formData {
                append(
                    key = "file",
                    value = "hello upload".toByteArray(),
                    headers = Headers.build {
                        append(HttpHeaders.ContentType, "text/plain")
                        append(HttpHeaders.ContentDisposition, "filename=\"hello.txt\"")
                    },
                )
            },
        )

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("hello.txt|text/plain|12|hello upload", response.bodyAsText())
        assertFalse(Files.exists(capturedTempFile!!))
    }

    @Test
    fun rejectsMissingOversizedAndUnsupportedFiles() = testApplication {
        application {
            routing {
                post("/upload") {
                    either<UploadError, Unit> {
                        receiveUploadedFile(
                            fieldName = "file",
                            maxBytes = 5,
                            allowedContentTypes = setOf("image/png"),
                            onError = { it },
                        ).use { }
                    }.fold(
                        ifLeft = { err ->
                            val status = when (err) {
                                UploadError.MissingFile -> HttpStatusCode.BadRequest
                                is UploadError.FileTooLarge -> HttpStatusCode.PayloadTooLarge
                                is UploadError.UnsupportedContentType -> HttpStatusCode.UnsupportedMediaType
                            }
                            call.respondText(err::class.simpleName.orEmpty(), status = status)
                        },
                        ifRight = { call.respondText("OK") },
                    )
                }
            }
        }

        val missing = client.submitFormWithBinaryData(
            url = "/upload",
            formData = formData { append("title", "no file here") },
        )
        assertEquals(HttpStatusCode.BadRequest, missing.status)
        assertEquals("MissingFile", missing.bodyAsText())

        val unsupported = client.submitFormWithBinaryData(
            url = "/upload",
            formData = formData {
                append(
                    key = "file",
                    value = "abc".toByteArray(),
                    headers = Headers.build {
                        append(HttpHeaders.ContentType, "text/plain")
                        append(HttpHeaders.ContentDisposition, "filename=\"a.txt\"")
                    },
                )
            },
        )
        assertEquals(HttpStatusCode.UnsupportedMediaType, unsupported.status)
        assertEquals("UnsupportedContentType", unsupported.bodyAsText())

        val tooLarge = client.submitFormWithBinaryData(
            url = "/upload",
            formData = formData {
                append(
                    key = "file",
                    value = "1234567890".toByteArray(),
                    headers = Headers.build {
                        append(HttpHeaders.ContentType, "image/png")
                        append(HttpHeaders.ContentDisposition, "filename=\"big.png\"")
                    },
                )
            },
        )
        assertEquals(HttpStatusCode.PayloadTooLarge, tooLarge.status)
        assertEquals("FileTooLarge", tooLarge.bodyAsText())
    }
}
