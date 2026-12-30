package com.denchic45.template.core.di

import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import com.denchic45.template.api.attachment.AttachmentApi
import com.denchic45.template.api.note.NoteApi
import com.denchic45.template.api.profile.AuthApi
import com.denchic45.template.api.profile.UserApi
import com.denchic45.template.api.project.ProjectApi
import com.denchic45.template.api.tag.TagApi
import com.denchic45.template.api.task.TaskApi
import com.denchic45.template.core.config.AppConfig
import com.denchic45.template.core.util.AuthLogger
import com.denchic45.template.core.util.KtorLogger
import com.denchic45.template.data.TokenManager
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import io.ktor.client.plugins.logging.Logger as KtorClientLogger

val networkModule = module {
    singleOf(::TokenManager)
    single {
        val tokenManager = get<TokenManager>()
        val appConfig = get<AppConfig>()

        HttpClient(CIO) {
            install(HttpTimeout) {
                requestTimeoutMillis = 30_000L
                connectTimeoutMillis = 10_000L
                socketTimeoutMillis = 30_000L
            }
            install(HttpRequestRetry) {
                maxRetries = 2
                exponentialDelay(base = 2.0, maxDelayMs = 4_000L, randomizationMs = 500L)
                retryIf { request, response ->
                    request.method in setOf(HttpMethod.Get, HttpMethod.Head) &&
                        response.status.value in setOf(429, 502, 503, 504)
                }
                retryOnExceptionIf { request, cause ->
                    request.method in setOf(HttpMethod.Get, HttpMethod.Head) &&
                        (cause is IOException || cause is HttpRequestTimeoutException)
                }
            }
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    prettyPrint = true
                    isLenient = true
                })
            }
            install(Logging) {
                logger = object : KtorClientLogger {
                    override fun log(message: String) {
                        KtorLogger.d { message }
                    }
                }
                level = if (Logger.config.minSeverity <= Severity.Debug) {
                    LogLevel.ALL
                } else {
                    LogLevel.NONE
                }
                sanitizeHeader { header -> header == HttpHeaders.Authorization }
            }
            defaultRequest {
                url(appConfig.apiBaseUrl)
                contentType(ContentType.Application.Json)
            }

            install(Auth) {
                bearer {
                    loadTokens {
                        val token = tokenManager.getToken() ?: return@loadTokens null

                        BearerTokens(
                            accessToken = token,
                            refreshToken = tokenManager.getRefreshToken()
                        )
                    }

                    refreshTokens {
                        AuthLogger.i { "Refreshing token..." }
                        tokenManager.refreshToken()?.let { response ->
                            AuthLogger.i { "Tokens refreshed" }
                            BearerTokens(response.accessToken, response.refreshToken)
                        }
                    }
                }
            }
        }
    }

    singleOf(::UserApi)
    singleOf(::ProjectApi)
    singleOf(::TaskApi)
    singleOf(::NoteApi)
    singleOf(::AttachmentApi)
    singleOf(::TagApi)

    singleOf(::AuthApi)
}
