package com.denchic45.template.api.tag

import com.denchic45.template.api.tag.model.TagId
import com.denchic45.template.api.tag.model.TagRequest
import com.denchic45.template.api.tag.model.TagResponse
import com.denchic45.template.api.response.ApiResult
import com.denchic45.template.api.response.EmptyApiResult
import com.denchic45.template.api.response.toEmptyResult
import com.denchic45.template.api.response.toResult
import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.http.ContentType
import io.ktor.http.contentType
class TagApi(private val client: HttpClient) {

    suspend fun getList(): ApiResult<List<TagResponse>> {
        return client.get("/tags").toResult()
    }

    suspend fun getById(id: TagId): ApiResult<TagResponse> {
        return client.get("/tags/${id.value}").toResult()
    }

    suspend fun create(request: TagRequest): ApiResult<TagResponse> {
        return client.post("/tags") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.toResult()
    }

    suspend fun update(id: TagId, request: TagRequest): ApiResult<TagResponse> {
        return client.put("/tags/${id.value}") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.toResult()
    }

    suspend fun delete(id: TagId): EmptyApiResult {
        return client.delete("/tags/${id.value}").toEmptyResult()
    }
}
