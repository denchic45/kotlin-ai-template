package com.denchic45.template.components.backend.jooby

import com.denchic45.template.components.backend.jooby.test.withJoobyTest
import com.denchic45.template.components.backend.jooby.util.UploadError
import com.denchic45.template.components.backend.jooby.util.receiveUploadedFile
import arrow.core.raise.either
import io.jooby.FileUpload
import io.jooby.StatusCode
import io.jooby.kt.Kooby
import io.jooby.test.MockContext
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull

class JoobyMultipartUploadTest {

    private class InMemoryFileUpload(
        private val fieldName: String,
        private val originalName: String,
        private val mimeType: String,
        private val data: ByteArray,
        private val reportedSize: Long = data.size.toLong(),
    ) : FileUpload {
        override fun getName(): String = fieldName
        override fun getFileName(): String = originalName
        override fun getContentType(): String = mimeType
        override fun stream(): InputStream = ByteArrayInputStream(data)
        override fun bytes(): ByteArray = data
        override fun path(): Path = error("Not backed by a Path in unit test")
        override fun getFileSize(): Long = reportedSize
        override fun close() = Unit
    }

    private fun testApp(
        maxBytes: Long = 1024L,
        allowedContentTypes: Set<String> = setOf("image/png", "audio/mp4"),
        onReceived: (Path, String, String?, Long) -> Unit = { _, _, _, _ -> },
        onErrorCaptured: (UploadError) -> Unit = {},
    ): Kooby = Kooby {
        post("/upload") {
            val result = either<UploadError, Unit> {
                receiveUploadedFile(
                    fieldName = "file",
                    maxBytes = maxBytes,
                    allowedContentTypes = allowedContentTypes,
                    onError = { it },
                ).use { uploaded ->
                    onReceived(
                        uploaded.tempFile,
                        uploaded.contentType,
                        uploaded.originalFileName,
                        uploaded.sizeBytes,
                    )
                }
            }
            result.fold(
                ifLeft = { err ->
                    onErrorCaptured(err)
                    ctx.setResponseCode(StatusCode.BAD_REQUEST).send(err.toString())
                },
                ifRight = {
                    ctx.send(StatusCode.CREATED)
                },
            )
        }
    }

    @Test
    fun `valid upload streams to temp file and cleans up on close`() {
        val payload = byteArrayOf(1, 2, 3, 4, 5)
        var capturedTempFile: Path? = null
        var capturedBytes: ByteArray? = null
        var capturedContentType: String? = null
        var capturedName: String? = null
        var capturedSize: Long? = null

        val app = testApp(
            onReceived = { tempFile, contentType, originalName, sizeBytes ->
                capturedTempFile = tempFile
                capturedBytes = Files.readAllBytes(tempFile)
                capturedContentType = contentType
                capturedName = originalName
                capturedSize = sizeBytes
            },
        )

        withJoobyTest(app) { router ->
            val ctx = MockContext().setFile(
                "file",
                InMemoryFileUpload("file", "photo.png", "image/png", payload),
            )
            router.post("/upload", ctx) { rsp ->
                assertEquals(StatusCode.CREATED, rsp.statusCode)
            }
        }

        assertNotNull(capturedTempFile)
        assertFalse(Files.exists(capturedTempFile))
        assertContentEquals(payload, capturedBytes)
        assertEquals("image/png", capturedContentType)
        assertEquals("photo.png", capturedName)
        assertEquals(payload.size.toLong(), capturedSize)
    }

    @Test
    fun `missing file part raises MissingFile`() {
        var error: UploadError? = null
        val app = testApp(onErrorCaptured = { error = it })
        withJoobyTest(app) { router ->
            router.post("/upload", MockContext()) { rsp ->
                assertEquals(StatusCode.BAD_REQUEST, rsp.statusCode)
            }
        }
        assertIs<UploadError.MissingFile>(error)
    }

    @Test
    fun `oversized file raises FileTooLarge when stream exceeds maxBytes`() {
        val payload = ByteArray(100) { it.toByte() }
        var error: UploadError? = null
        val app = testApp(maxBytes = 10L, onErrorCaptured = { error = it })
        withJoobyTest(app) { router ->
            // Report smaller size to verify streaming enforcement also catches oversized content.
            val ctx = MockContext().setFile(
                "file",
                InMemoryFileUpload("file", "big.png", "image/png", payload, reportedSize = 5L),
            )
            router.post("/upload", ctx) { rsp ->
                assertEquals(StatusCode.BAD_REQUEST, rsp.statusCode)
            }
        }
        assertEquals(UploadError.FileTooLarge(10L), error)
    }

    @Test
    fun `disallowed MIME type raises UnsupportedContentType`() {
        var error: UploadError? = null
        val app = testApp(onErrorCaptured = { error = it })
        withJoobyTest(app) { router ->
            val ctx = MockContext().setFile(
                "file",
                InMemoryFileUpload("file", "bad.exe", "application/x-msdownload", byteArrayOf(1, 2)),
            )
            router.post("/upload", ctx) { rsp ->
                assertEquals(StatusCode.BAD_REQUEST, rsp.statusCode)
            }
        }
        assertEquals(
            UploadError.UnsupportedContentType("application/x-msdownload", setOf("image/png", "audio/mp4")),
            error,
        )
    }

    @Test
    fun `MIME type with charset parameter is normalized and accepted`() {
        var capturedContentType: String? = null
        val app = testApp(
            onReceived = { _, contentType, _, _ ->
                capturedContentType = contentType
            },
        )
        withJoobyTest(app) { router ->
            val ctx = MockContext().setFile(
                "file",
                InMemoryFileUpload("file", "photo.png", "Image/PNG; charset=utf-8", byteArrayOf(1, 2, 3)),
            )
            router.post("/upload", ctx) { rsp ->
                assertEquals(StatusCode.CREATED, rsp.statusCode)
            }
        }
        assertEquals("image/png", capturedContentType)
    }
}
