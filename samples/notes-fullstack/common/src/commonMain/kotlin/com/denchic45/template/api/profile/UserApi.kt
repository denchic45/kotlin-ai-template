package com.denchic45.template.api.profile

import com.denchic45.template.api.profile.model.UserResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import com.denchic45.template.api.response.ApiResult
import com.denchic45.template.api.response.toResult

class UserApi(private val client: HttpClient) {
    suspend fun getUser(): ApiResult<UserResponse> {
        return client.get("/user").toResult()
    }
}