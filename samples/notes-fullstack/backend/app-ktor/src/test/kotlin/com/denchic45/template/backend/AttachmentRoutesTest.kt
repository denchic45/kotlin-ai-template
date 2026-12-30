package com.denchic45.template.backend

import com.denchic45.template.api.attachment.model.AttachmentResponse
import com.denchic45.template.api.attachment.model.AttachmentType
import com.denchic45.template.api.note.model.NoteRequest
import com.denchic45.template.api.note.model.NoteResponse
import com.denchic45.template.api.profile.model.RegisterRequest
import com.denchic45.template.api.profile.model.TokensResponse
import com.denchic45.template.backend.core.database.resetDatabase
import com.denchic45.template.backend.core.util.json
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AttachmentRoutesTest {

    private fun testClient(block: io.ktor.server.testing.ApplicationTestBuilder) = block.createClient {
        install(ContentNegotiation) {
            json(json)
        }
    }

    @Test
    fun `upload list download range delete and ownership check`() = testApplication {
        application {
            configureApp(isTest = true)
            resetDatabase()
        }

        val client = testClient(this)

        // Register user A and user B
        val tokenA = client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("a@example.com", "password123", "User A"))
        }.body<TokensResponse>().accessToken

        val tokenB = client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("b@example.com", "password123", "User B"))
        }.body<TokensResponse>().accessToken

        // Create note owned by user A
        val noteA = client.post("/notes") {
            header(HttpHeaders.Authorization, "Bearer $tokenA")
            contentType(ContentType.Application.Json)
            setBody(NoteRequest(title = "Note with attachments", content = "Hello"))
        }.body<NoteResponse>()

        // 1. Upload image
        val imageBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 1, 2, 3, 4)
        val uploadImageResponse = client.submitFormWithBinaryData(
            url = "/notes/${noteA.id.value}/attachments",
            formData = formData {
                append(
                    key = "file",
                    value = imageBytes,
                    headers = Headers.build {
                        append(HttpHeaders.ContentType, "image/png")
                        append(HttpHeaders.ContentDisposition, "filename=\"photo.png\"")
                    },
                )
            },
        ) {
            header(HttpHeaders.Authorization, "Bearer $tokenA")
        }
        assertEquals(HttpStatusCode.Created, uploadImageResponse.status)
        val imageAttachment = uploadImageResponse.body<AttachmentResponse>()
        assertEquals(AttachmentType.IMAGE, imageAttachment.type)
        assertEquals("image/png", imageAttachment.mimeType)
        assertEquals(imageBytes.size.toLong(), imageAttachment.sizeBytes)
        assertEquals("/attachments/${imageAttachment.id.value}/content", imageAttachment.downloadUrl)

        // 2. Upload audio with duration_ms
        val audioBytes = "0123456789abcdef".encodeToByteArray()
        val uploadAudioResponse = client.submitFormWithBinaryData(
            url = "/notes/${noteA.id.value}/attachments",
            formData = formData {
                append(
                    key = "file",
                    value = audioBytes,
                    headers = Headers.build {
                        append(HttpHeaders.ContentType, "audio/mp4")
                        append(HttpHeaders.ContentDisposition, "filename=\"voice.m4a\"")
                    },
                )
            },
        ) {
            header(HttpHeaders.Authorization, "Bearer $tokenA")
            parameter("duration_ms", 4200L)
        }
        assertEquals(HttpStatusCode.Created, uploadAudioResponse.status)
        val audioAttachment = uploadAudioResponse.body<AttachmentResponse>()
        assertEquals(AttachmentType.AUDIO, audioAttachment.type)
        assertEquals(4200L, audioAttachment.durationMs)

        // 3. List attachments
        val listResponse = client.get("/notes/${noteA.id.value}/attachments") {
            header(HttpHeaders.Authorization, "Bearer $tokenA")
        }
        assertEquals(HttpStatusCode.OK, listResponse.status)
        val listed = listResponse.body<List<AttachmentResponse>>()
        assertEquals(2, listed.size)

        // 4. Download image (verify bytes, content-type, cache-control)
        val downloadImageResponse = client.get(imageAttachment.downloadUrl) {
            header(HttpHeaders.Authorization, "Bearer $tokenA")
        }
        assertEquals(HttpStatusCode.OK, downloadImageResponse.status)
        assertEquals("image/png", downloadImageResponse.headers[HttpHeaders.ContentType]?.substringBefore(';'))
        assertNotNull(downloadImageResponse.headers[HttpHeaders.CacheControl])
        assertContentEquals(imageBytes, downloadImageResponse.body<ByteArray>())

        // 5. Download audio with Range header (206 Partial Content)
        val rangeResponse = client.get(audioAttachment.downloadUrl) {
            header(HttpHeaders.Authorization, "Bearer $tokenA")
            header(HttpHeaders.Range, "bytes=0-3")
        }
        assertEquals(HttpStatusCode.PartialContent, rangeResponse.status)
        assertContentEquals("0123".encodeToByteArray(), rangeResponse.body<ByteArray>())

        // 6. Ownership check: user B cannot list, download, or delete user A's attachments
        val forbiddenList = client.get("/notes/${noteA.id.value}/attachments") {
            header(HttpHeaders.Authorization, "Bearer $tokenB")
        }
        assertEquals(HttpStatusCode.NotFound, forbiddenList.status)

        val forbiddenDownload = client.get(imageAttachment.downloadUrl) {
            header(HttpHeaders.Authorization, "Bearer $tokenB")
        }
        assertEquals(HttpStatusCode.NotFound, forbiddenDownload.status)

        val forbiddenDelete = client.delete("/attachments/${imageAttachment.id.value}") {
            header(HttpHeaders.Authorization, "Bearer $tokenB")
        }
        assertEquals(HttpStatusCode.NotFound, forbiddenDelete.status)

        // 7. Unsupported MIME type -> 400 Bad Request
        val badMimeResponse = client.submitFormWithBinaryData(
            url = "/notes/${noteA.id.value}/attachments",
            formData = formData {
                append(
                    key = "file",
                    value = byteArrayOf(1, 2, 3),
                    headers = Headers.build {
                        append(HttpHeaders.ContentType, "application/x-msdownload")
                        append(HttpHeaders.ContentDisposition, "filename=\"malware.exe\"")
                    },
                )
            },
        ) {
            header(HttpHeaders.Authorization, "Bearer $tokenA")
        }
        assertEquals(HttpStatusCode.BadRequest, badMimeResponse.status)

        // 8. Delete image attachment
        val deleteResponse = client.delete("/attachments/${imageAttachment.id.value}") {
            header(HttpHeaders.Authorization, "Bearer $tokenA")
        }
        assertEquals(HttpStatusCode.NoContent, deleteResponse.status)

        val afterDeleteDownload = client.get(imageAttachment.downloadUrl) {
            header(HttpHeaders.Authorization, "Bearer $tokenA")
        }
        assertEquals(HttpStatusCode.NotFound, afterDeleteDownload.status)

        val afterDeleteList = client.get("/notes/${noteA.id.value}/attachments") {
            header(HttpHeaders.Authorization, "Bearer $tokenA")
        }.body<List<AttachmentResponse>>()
        assertTrue(afterDeleteList.none { it.id == imageAttachment.id })
    }
}
