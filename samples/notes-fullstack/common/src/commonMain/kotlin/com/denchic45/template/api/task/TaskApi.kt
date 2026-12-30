package com.denchic45.template.api.task

import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.response.ApiResult
import com.denchic45.template.api.response.EmptyApiResult
import com.denchic45.template.api.response.toEmptyResult
import com.denchic45.template.api.response.toResult
import com.denchic45.template.api.task.model.TaskId
import com.denchic45.template.api.task.model.TaskRequest
import com.denchic45.template.api.task.model.TaskResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
class TaskApi(private val client: HttpClient) {

    suspend fun getByProjectId(projectId: ProjectId): ApiResult<List<TaskResponse>> {
        return client.get("/projects/${projectId.value}/tasks").toResult()
    }

    suspend fun getById(id: TaskId): ApiResult<TaskResponse> {
        return client.get("/tasks/${id.value}").toResult()
    }

    suspend fun create(request: TaskRequest): ApiResult<TaskResponse> {
        return client.post("/tasks") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.toResult()
    }

    suspend fun update(id: TaskId, request: TaskRequest): ApiResult<TaskResponse> {
        return client.put("/tasks/${id.value}") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.toResult()
    }

    suspend fun delete(id: TaskId): EmptyApiResult {
        return client.delete("/tasks/${id.value}").toEmptyResult()
    }
}
