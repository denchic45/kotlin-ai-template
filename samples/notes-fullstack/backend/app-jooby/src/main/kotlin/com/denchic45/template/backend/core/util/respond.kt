package com.denchic45.template.backend.core.util

import arrow.core.Either
import arrow.core.None
import arrow.core.Option
import arrow.core.Some
import com.denchic45.template.api.error.ApiError
import io.jooby.Context
import io.jooby.StatusCode

context(ctx: Context)
inline fun <reified A : Any> Either<ApiError, A>.respond(
    successStatus: StatusCode = StatusCode.OK
): Context = when (this) {
    is Either.Left -> value.respond()
    is Either.Right -> if (value is Unit) {
        ctx.send(StatusCode.NO_CONTENT)
    } else {
        ctx.setResponseCode(successStatus).sendJson(value)
    }
}

context(ctx: Context)
fun Option<ApiError>.respond(
    successStatus: StatusCode = StatusCode.OK
): Context = when (this) {
    None -> ctx.setResponseCode(successStatus).sendJson(mapOf("status" to "success"))
    is Some -> value.respond()
}

context(ctx: Context)
fun ApiError.respond(): Context =
    ctx.setResponseCode(httpCode.value).sendJson(this)