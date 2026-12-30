/*
 * @component: jooby-utils
 * @module: components:backend-jooby
 * @targets: jvm
 * @requires: jooby-kotlin, arrow-core, kotlinx-serialization-json
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.jooby.util

import arrow.core.Either
import arrow.core.None
import arrow.core.Option
import arrow.core.Some
import arrow.core.raise.Raise
import arrow.core.raise.either
import io.jooby.Context
import io.jooby.StatusCode
import io.jooby.kt.HandlerContext

interface HttpError {
    val statusCode: Int
    val message: String
}

context(ctx: Context)
inline fun <reified E : HttpError, reified A : Any> Either<E, A>.respond(
    successStatus: StatusCode = StatusCode.OK
) {
    when (this) {
        is Either.Left -> value.respond()
        is Either.Right -> ctx.setResponseCode(successStatus).sendJson(value)
    }
}

context(ctx: Context)
inline fun <reified E : HttpError> Option<E>.respond(
    successStatus: StatusCode = StatusCode.OK
) {
    when (this) {
        None -> ctx.setResponseCode(successStatus).sendJson(mapOf("status" to "success"))
        is Some -> value.respond()
    }
}

context(ctx: Context)
inline fun <reified E : HttpError> E.respond() {
    ctx.setResponseCode(statusCode).sendJson(this)
}

inline fun <reified E : HttpError, reified A : Any> HandlerContext.routeEither(
    successStatus: StatusCode = StatusCode.OK,
    block: Raise<E>.() -> A
): Unit = with(ctx) {
    either(block).respond(successStatus)
}
