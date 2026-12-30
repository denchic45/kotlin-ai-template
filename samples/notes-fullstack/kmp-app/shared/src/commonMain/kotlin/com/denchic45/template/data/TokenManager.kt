package com.denchic45.template.data

import com.denchic45.template.api.profile.model.RefreshTokenRequest
import com.denchic45.template.api.profile.model.TokensResponse
import com.denchic45.template.api.response.toResult
import com.denchic45.template.core.network.safeFetch
import com.denchic45.template.core.presentation.error.ApiFailure
import com.denchic45.template.core.util.AuthLogger
import com.denchic45.template.data.storage.AuthSettingsStorage
import io.ktor.client.plugins.auth.providers.RefreshTokensParams
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.flow.first

class TokenManager(
    private val storage: AuthSettingsStorage
) {

    suspend fun getToken(): String? = storage.token.first()
    suspend fun getRefreshToken(): String? = storage.refreshToken.first()

    context(params: RefreshTokensParams)
    suspend fun refreshToken(): TokensResponse? {
        val refreshToken = storage.refreshToken.first() ?: return null

        return safeFetch {
            params.client.post("/auth/refresh") {
                contentType(ContentType.Application.Json)
                setBody(RefreshTokenRequest(refreshToken))
                with(params) {
                    markAsRefreshTokenRequest()
                }
            }.toResult<TokensResponse>()
        }.onRight { response ->
            storage.updateSettings {
                it.copy(
                    token = response.accessToken,
                    refreshToken = response.refreshToken
                )
            }
        }.onLeft { failure ->
            if (failure is ApiFailure && (failure.error.httpCode == HttpStatusCode.Unauthorized || failure.error.httpCode == HttpStatusCode.BadRequest)) {
                AuthLogger.e { "Refresh token is invalid, logging out..." }
                storage.updateSettings { it.copy(token = null, refreshToken = null) }
            }
        }.fold(
            ifLeft = { null },
            ifRight = { it }
        )
    }
}
