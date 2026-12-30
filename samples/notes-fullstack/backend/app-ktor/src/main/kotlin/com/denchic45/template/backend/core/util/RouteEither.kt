package com.denchic45.template.backend.core.util

import arrow.core.raise.Raise
import arrow.core.raise.either
import com.denchic45.template.api.error.ApiError
import io.ktor.http.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.util.*

val RouteEitherHandledKey = AttributeKey<Unit>("RouteEitherHandled")

suspend inline fun <reified T : Any> RoutingContext.routeEither(
    status: HttpStatusCode = HttpStatusCode.OK,
    crossinline block: suspend Raise<ApiError>.() -> T
) {
    either<ApiError, T> { block() }.fold(
        ifLeft = { error ->
            call.attributes.put(RouteEitherHandledKey, Unit)
            call.respond(error.httpCode, error)
        },
        ifRight = { value ->
            if (value is Unit) {
                call.respond(HttpStatusCode.NoContent)
            } else {
                call.respond(status, value)
            }
        }
    )
}
