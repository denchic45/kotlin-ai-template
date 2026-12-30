package com.denchic45.template.api.note

import com.denchic45.template.api.note.model.NoteContext
import com.denchic45.template.api.note.model.NoteFilter
import com.denchic45.template.api.note.model.NoteId
import com.denchic45.template.api.note.model.NoteRequest
import com.denchic45.template.api.note.model.NoteResponse
import com.denchic45.template.api.response.ApiResult
import com.denchic45.template.api.response.EmptyApiResult
import com.denchic45.template.api.response.toEmptyResult
import com.denchic45.template.api.response.toResult
import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.datetime.LocalDateTime
class NoteApi(private val client: HttpClient) {

    suspend fun getList(
        offset: Int,
        limit: Int,
        filter: NoteFilter = NoteFilter()
    ): ApiResult<List<NoteResponse>> {
        return client.get("/notes") {
            parameter("offset", offset)
            parameter("limit", limit)
            parameter("q", filter.searchQuery.takeIf { it.isNotBlank() })
            parameter("has_reminder", filter.hasReminderOnly.takeIf { it })
            parameter("sort", filter.sortOrder.name)
            
            when (val context = filter.context) {
                is NoteContext.Project -> parameter("project_id", context.id.value.toString())
                NoteContext.Archive -> parameter("context", "archive")
                NoteContext.Trash -> parameter("context", "trash")
                NoteContext.Inbox -> parameter("context", "inbox")
                NoteContext.All -> Unit
            }
            
            if (filter.selectedTagIds.isNotEmpty()) {
                parameter("tags", filter.selectedTagIds.joinToString(",") { it.value.toString() })
            }
        }.toResult()
    }

    suspend fun getById(id: NoteId): ApiResult<NoteResponse> {
        return client.get("/notes/${id.value}").toResult()
    }

    suspend fun create(request: NoteRequest): ApiResult<NoteResponse> {
        return client.post("/notes") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.toResult()
    }

    suspend fun update(id: NoteId, request: NoteRequest): ApiResult<NoteResponse> {
        return client.put("/notes/${id.value}") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.toResult()
    }

    suspend fun updatePinned(id: NoteId, isPinned: Boolean = true): ApiResult<NoteResponse> {
        return client.put("/notes/${id.value}/pin") {
            parameter("is_pinned", isPinned)
        }.toResult()
    }

    suspend fun updateArchived(id: NoteId, isArchived: Boolean = true): ApiResult<NoteResponse> {
        return client.put("/notes/${id.value}/archive") {
            parameter("is_archived", isArchived)
        }.toResult()
    }

    suspend fun updateDeleted(id: NoteId, isDeleted: Boolean = true): ApiResult<NoteResponse> {
        return client.put("/notes/${id.value}/trash") {
            parameter("is_deleted", isDeleted)
        }.toResult()
    }

    suspend fun updateReminder(id: NoteId, reminder: LocalDateTime?): ApiResult<NoteResponse> {
        return client.put("/notes/${id.value}/reminder") {
            parameter("reminder", reminder?.toString())
        }.toResult()
    }

    suspend fun delete(id: NoteId): EmptyApiResult {
        return client.delete("/notes/${id.value}").toEmptyResult()
    }
}
