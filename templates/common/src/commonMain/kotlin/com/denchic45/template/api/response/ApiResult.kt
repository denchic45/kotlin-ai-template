package com.denchic45.template.api.response

import arrow.core.Either
import arrow.core.getOrElse
import arrow.core.left
import arrow.core.right
import com.denchic45.template.api.error.ApiError
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json

typealias ApiResult<T> = Either<ApiError, T>
typealias EmptyApiResult = ApiResult<Unit>

suspend inline fun <reified T> HttpResponse.toResult(): ApiResult<T> =
    if (status.isSuccess()) body<T>().right() else body<ApiError>().left()

suspend inline fun HttpResponse.toEmptyResult(): EmptyApiResult =
    if (status.isSuccess()) Unit.right() else body<ApiError>().left()

fun <T> ApiResult<T>.getOrThrow(): T = getOrElse { throw ApiException(it) }

class ApiException(val error: ApiError) : Exception(error.message)

suspend inline fun <reified T> HttpResponse.bodyOrNull(json: Json = Json { ignoreUnknownKeys = true }): T? =
    try {
        json.decodeFromString<T>(bodyAsText())
    } catch (_: Exception) {
        null
    }
