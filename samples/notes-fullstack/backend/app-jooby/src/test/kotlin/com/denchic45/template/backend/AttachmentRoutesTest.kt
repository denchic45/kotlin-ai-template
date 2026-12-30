package com.denchic45.template.backend

import com.denchic45.template.api.attachment.model.AttachmentResponse
import com.denchic45.template.api.attachment.model.AttachmentType
import com.denchic45.template.api.note.model.NoteRequest
import com.denchic45.template.api.note.model.NoteResponse
import com.denchic45.template.api.profile.model.RegisterRequest
import com.denchic45.template.api.profile.model.TokensResponse
import com.denchic45.template.backend.core.database.resetDatabase
import com.denchic45.template.backend.core.util.json
import io.jooby.FileUpload
import io.jooby.StatusCode
import io.jooby.test.MockContext
import io.jooby.test.MockResponse
import io.jooby.test.MockRouter
import org.koin.core.context.stopKoin
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AttachmentRoutesTest {

    private class InMemoryFileUpload(
        private val fieldName: String,
        private val originalName: String,
        private val mimeType: String,
        private val data: ByteArray,
    ) : FileUpload {
        override fun getName(): String = fieldName
        override fun getFileName(): String = originalName
        override fun getContentType(): String = mimeType
        override fun stream(): InputStream = ByteArrayInputStream(data)
        override fun bytes(): ByteArray = data
        override fun path(): Path = error("Not backed by a Path in unit test")
        override fun getFileSize(): Long = data.size.toLong()
        override fun close() = Unit
    }

    private inline fun <reified T> MockResponse.decodeJson(): T {
        val raw = when (val v = value()) {
            is String -> v
            is ByteArray -> String(v, StandardCharsets.UTF_8)
            is InputStream -> v.use { it.readBytes().toString(StandardCharsets.UTF_8) }
            else -> error("Unexpected MockResponse value: $v")
        }
        return json.decodeFromString(raw)
    }

    private fun MockResponse.readBytes(): ByteArray = when (val v = value()) {
        is ByteArray -> v
        is InputStream -> v.use { it.readBytes() }
        is String -> v.toByteArray(StandardCharsets.UTF_8)
        else -> error("Unexpected MockResponse value: $v")
    }

    private fun MockResponse.headerValue(name: String): String? =
        headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.toString()

    @Test
    fun `upload list download range delete and ownership check`() {
        val app = Application(isTest = true)
        resetDatabase()
        try {
            val router = MockRouter(app).setFullExecution(true)

            // Register user A and user B
            val tokenA = run {
                var token = ""
                val ctx = MockContext()
                    .setRequestHeader("Content-Type", "application/json")
                    .setBody(json.encodeToString(RegisterRequest("a@example.com", "password123", "User A")))
                router.post("/auth/register", ctx) { rsp ->
                    assertEquals(StatusCode.OK, rsp.statusCode)
                    token = rsp.decodeJson<TokensResponse>().accessToken
                }
                token
            }

            val tokenB = run {
                var token = ""
                val ctx = MockContext()
                    .setRequestHeader("Content-Type", "application/json")
                    .setBody(json.encodeToString(RegisterRequest("b@example.com", "password123", "User B")))
                router.post("/auth/register", ctx) { rsp ->
                    assertEquals(StatusCode.OK, rsp.statusCode)
                    token = rsp.decodeJson<TokensResponse>().accessToken
                }
                token
            }

            // Create note owned by user A
            val noteA = run {
                var created: NoteResponse? = null
                val ctx = MockContext()
                    .setRequestHeader("Authorization", "Bearer $tokenA")
                    .setRequestHeader("Content-Type", "application/json")
                    .setBody(json.encodeToString(NoteRequest(title = "Note with attachments", content = "Hello")))
                router.post("/notes", ctx) { rsp ->
                    assertEquals(StatusCode.OK, rsp.statusCode)
                    created = rsp.decodeJson<NoteResponse>()
                }
                assertNotNull(created)
            }

            // 1. Upload PNG image
            val imageBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 1, 2, 3, 4)
            val imageAttachment = run {
                var created: AttachmentResponse? = null
                val ctx = MockContext()
                    .setRequestHeader("Authorization", "Bearer $tokenA")
                    .setFile("file", InMemoryFileUpload("file", "photo.png", "image/png", imageBytes))
                router.post("/notes/${noteA.id.value}/attachments", ctx) { rsp ->
                    assertEquals(StatusCode.CREATED, rsp.statusCode)
                    created = rsp.decodeJson<AttachmentResponse>()
                }
                assertNotNull(created)
            }
            assertEquals(AttachmentType.IMAGE, imageAttachment.type)
            assertEquals("image/png", imageAttachment.mimeType)
            assertEquals(imageBytes.size.toLong(), imageAttachment.sizeBytes)
            assertEquals("/attachments/${imageAttachment.id.value}/content", imageAttachment.downloadUrl)

            // 2. Upload M4A audio with duration_ms
            val audioBytes = "0123456789abcdef".encodeToByteArray()
            val audioAttachment = run {
                var created: AttachmentResponse? = null
                val ctx = MockContext()
                    .setRequestHeader("Authorization", "Bearer $tokenA")
                    .setQueryString("?duration_ms=4200")
                    .setFile("file", InMemoryFileUpload("file", "voice.m4a", "audio/mp4", audioBytes))
                router.post("/notes/${noteA.id.value}/attachments", ctx) { rsp ->
                    assertEquals(StatusCode.CREATED, rsp.statusCode)
                    created = rsp.decodeJson<AttachmentResponse>()
                }
                assertNotNull(created)
            }
            assertEquals(AttachmentType.AUDIO, audioAttachment.type)
            assertEquals(4200L, audioAttachment.durationMs)

            // 3. List attachments
            run {
                val ctx = MockContext().setRequestHeader("Authorization", "Bearer $tokenA")
                router.get("/notes/${noteA.id.value}/attachments", ctx) { rsp ->
                    assertEquals(StatusCode.OK, rsp.statusCode)
                    assertEquals(2, rsp.decodeJson<List<AttachmentResponse>>().size)
                }
            }

            // 4. Download image (verify bytes, content-type, cache-control)
            run {
                val ctx = MockContext().setRequestHeader("Authorization", "Bearer $tokenA")
                router.get(imageAttachment.downloadUrl, ctx) { rsp ->
                    assertEquals(StatusCode.OK, rsp.statusCode)
                    assertEquals("image/png", rsp.headerValue("Content-Type")?.substringBefore(';'))
                    assertNotNull(rsp.headerValue("Cache-Control"))
                    assertContentEquals(imageBytes, rsp.readBytes())
                }
            }

            // 5. Download audio with Range header (206 Partial Content)
            run {
                val ctx = MockContext()
                    .setRequestHeader("Authorization", "Bearer $tokenA")
                    .setRequestHeader("Range", "bytes=0-3")
                router.get(audioAttachment.downloadUrl, ctx) { rsp ->
                    assertEquals(StatusCode.PARTIAL_CONTENT, rsp.statusCode)
                    assertContentEquals("0123".encodeToByteArray(), rsp.readBytes())
                }
            }

            // 6. Ownership check: user B cannot list, download, or delete user A's attachments
            run {
                val ctx = MockContext().setRequestHeader("Authorization", "Bearer $tokenB")
                router.get("/notes/${noteA.id.value}/attachments", ctx) { rsp ->
                    assertEquals(StatusCode.NOT_FOUND, rsp.statusCode)
                }
            }
            run {
                val ctx = MockContext().setRequestHeader("Authorization", "Bearer $tokenB")
                router.get(imageAttachment.downloadUrl, ctx) { rsp ->
                    assertEquals(StatusCode.NOT_FOUND, rsp.statusCode)
                }
            }
            run {
                val ctx = MockContext().setRequestHeader("Authorization", "Bearer $tokenB")
                router.delete("/attachments/${imageAttachment.id.value}", ctx) { rsp ->
                    assertEquals(StatusCode.NOT_FOUND, rsp.statusCode)
                }
            }

            // 7. Unsupported MIME type -> 400 Bad Request
            run {
                val ctx = MockContext()
                    .setRequestHeader("Authorization", "Bearer $tokenA")
                    .setFile(
                        "file",
                        InMemoryFileUpload("file", "malware.exe", "application/x-msdownload", byteArrayOf(1, 2, 3)),
                    )
                router.post("/notes/${noteA.id.value}/attachments", ctx) { rsp ->
                    assertEquals(StatusCode.BAD_REQUEST, rsp.statusCode)
                }
            }

            // 8. Delete image attachment
            run {
                val ctx = MockContext().setRequestHeader("Authorization", "Bearer $tokenA")
                router.delete("/attachments/${imageAttachment.id.value}", ctx) { rsp ->
                    assertEquals(StatusCode.NO_CONTENT, rsp.statusCode)
                }
            }
            run {
                val ctx = MockContext().setRequestHeader("Authorization", "Bearer $tokenA")
                router.get(imageAttachment.downloadUrl, ctx) { rsp ->
                    assertEquals(StatusCode.NOT_FOUND, rsp.statusCode)
                }
            }
            run {
                val ctx = MockContext().setRequestHeader("Authorization", "Bearer $tokenA")
                router.get("/notes/${noteA.id.value}/attachments", ctx) { rsp ->
                    assertEquals(StatusCode.OK, rsp.statusCode)
                    val remaining = rsp.decodeJson<List<AttachmentResponse>>()
                    assertTrue(remaining.none { it.id == imageAttachment.id })
                }
            }
        } finally {
            stopKoin()
        }
    }
}
