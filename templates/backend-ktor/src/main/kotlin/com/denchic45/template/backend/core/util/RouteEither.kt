package com.denchic45.template.backend.core.util

import arrow.core.raise.Raise
import arrow.core.raise.either
import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.error.FieldViolation
import com.denchic45.template.api.error.InvalidRequest
import com.denchic45.template.backend.core.validation.ValidationScope
import com.denchic45.template.backend.core.validation.validateOrRaise
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.RoutingContext
import io.ktor.util.AttributeKey
import kotlinx.serialization.json.Json

val defaultJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

val RouteEitherHandledKey: AttributeKey<Unit> = AttributeKey("RouteEitherHandled")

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
suspend inline fun <reified T : Any> RoutingContext.receiveValidated(
    noinline block: ValidationScope.(T) -> Unit,
): T = call.receive<T>().validated(block)
