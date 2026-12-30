package com.denchic45.template.api.project

import com.denchic45.template.api.project.model.ProjectId
import com.denchic45.template.api.project.model.ProjectRequest
import com.denchic45.template.api.project.model.ProjectResponse
import com.denchic45.template.api.response.ApiResult
import com.denchic45.template.api.response.EmptyApiResult
import com.denchic45.template.api.response.toEmptyResult
import com.denchic45.template.api.response.toResult
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
class ProjectApi(private val client: HttpClient) {

    suspend fun getList(offset: Int, limit: Int): ApiResult<List<ProjectResponse>> {
        return client.get("/projects").toResult()
    }

    suspend fun getById(id: ProjectId): ApiResult<ProjectResponse> {
        return client.get("/projects/${id.value}").toResult()
    }

    suspend fun create(request: ProjectRequest): ApiResult<ProjectResponse> {
        return client.post("/projects") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.toResult()
    }

    suspend fun update(id: ProjectId, request: ProjectRequest): ApiResult<ProjectResponse> {
        return client.put("/projects/${id.value}") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.toResult()
    }

    suspend fun delete(id: ProjectId): EmptyApiResult {
        return client.delete("/projects/${id.value}").toEmptyResult()
    }
}
