package com.denchic45.template.api.attachment

import com.denchic45.template.api.attachment.model.AttachmentId
import com.denchic45.template.api.attachment.model.AttachmentResponse
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.response.ApiResult
import com.denchic45.template.api.response.EmptyApiResult
import com.denchic45.template.api.response.toEmptyResult
import com.denchic45.template.api.response.toResult
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders

class AttachmentApi(private val client: HttpClient) {

    suspend fun getByNoteId(noteId: NoteId): ApiResult<List<AttachmentResponse>> {
        return client.get("/notes/${noteId.value}/attachments").toResult()
    }

    suspend fun upload(
        noteId: NoteId,
        fileName: String,
        contentType: String,
        bytes: ByteArray,
        durationMs: Long? = null,
    ): ApiResult<AttachmentResponse> {
        return client.submitFormWithBinaryData(
            url = "/notes/${noteId.value}/attachments",
            formData = formData {
                append(
                    key = "file",
                    value = bytes,
                    headers = Headers.build {
                        append(HttpHeaders.ContentType, contentType)
                        append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                    },
                )
            },
        ) {
            if (durationMs != null) {
                parameter("duration_ms", durationMs)
            }
        }.toResult()
    }

    suspend fun delete(id: AttachmentId): EmptyApiResult {
        return client.delete("/attachments/${id.value}").toEmptyResult()
    }
}
