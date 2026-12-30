package com.denchic45.template.api.profile

import com.denchic45.template.api.profile.model.LoginRequest
import com.denchic45.template.api.profile.model.RefreshTokenRequest
import com.denchic45.template.api.profile.model.RegisterRequest
import com.denchic45.template.api.profile.model.TokensResponse
import com.denchic45.template.api.response.ApiResult
import com.denchic45.template.api.response.toResult
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

class AuthApi(private val client: HttpClient) {

    suspend fun login(request: LoginRequest): ApiResult<TokensResponse> {
        return client.post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.toResult()
    }

    suspend fun register(request: RegisterRequest): ApiResult<TokensResponse> {
        return client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.toResult()
    }

    suspend fun refreshToken(refreshToken: String): ApiResult<TokensResponse> {
        return client.post("/auth/refresh") {
            contentType(ContentType.Application.Json)
            setBody(RefreshTokenRequest(refreshToken))
        }.toResult()
    }
}