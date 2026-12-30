package com.denchic45.template.backend.core.util

import arrow.core.Either
import arrow.core.raise.Raise
import arrow.core.raise.either
import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.error.FieldViolation
import com.denchic45.template.api.error.InvalidRequest
import com.denchic45.template.backend.core.validation.ValidationScope
import com.denchic45.template.backend.core.validation.validateOrRaise
import io.jooby.Context
import io.jooby.MediaType
import io.jooby.StatusCode
import io.jooby.kt.HandlerContext
import kotlinx.serialization.json.Json

val defaultJson: Json = Json { encodeDefaults = false }

inline fun <reified T> Context.sendJson(data: T): Context {
    responseType = MediaType.json
    return send(defaultJson.encodeToString(data))
}

inline fun <reified T : Any> Context.body(): T =
    defaultJson.decodeFromString(body().value())

context(ctx: Context)
inline fun <reified A : Any> Either<ApiError, A>.respond(
    successStatus: StatusCode = StatusCode.OK
) {
    when (this) {
        is Either.Left -> ctx.setResponseCode(value.httpCode.value).sendJson(value)
        is Either.Right -> ctx.setResponseCode(successStatus).sendJson(value)
    }
}

inline fun <reified A : Any> HandlerContext.routeEither(
    successStatus: StatusCode = StatusCode.OK,
    block: Raise<ApiError>.() -> A
): Unit = with(ctx) {
    either(block).respond(successStatus)
}

context(raise: Raise<ApiError>)
inline fun <T> T.validated(
    crossinline block: ValidationScope.(T) -> Unit,
): T = validateOrRaise(
    onInvalid = { list ->
        InvalidRequest(list.map { FieldViolation(it.field, it.code, it.message) })
    },
    block = block,
)

context(raise: Raise<ApiError>)
inline fun <reified T : Any> HandlerContext.bodyValidated(
    noinline block: ValidationScope.(T) -> Unit,
): T = ctx.body<T>().validated(block)
