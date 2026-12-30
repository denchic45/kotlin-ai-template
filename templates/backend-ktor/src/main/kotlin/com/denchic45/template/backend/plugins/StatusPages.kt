package com.denchic45.template.backend.plugins

import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.error.BadRequestError
import com.denchic45.template.api.error.InternalServerError
import com.denchic45.template.api.error.NotFoundError
import com.denchic45.template.backend.core.util.RouteEitherHandledKey
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond

fun Application.configureStatusPages() {
    install(StatusPages) {
        exception<BadRequestException> { call, cause ->
            call.application.environment.log.warn("Bad request: ${cause.message}")
            call.respond<ApiError>(HttpStatusCode.BadRequest, BadRequestError(cause.message.orEmpty()))
        }
        exception<Throwable> { call, cause ->
            call.application.environment.log.error("Unhandled exception: ${cause.message}", cause)
            val (status, response) = when (cause) {
                is NoSuchElementException -> HttpStatusCode.NotFound to NotFoundError(cause.message.orEmpty())
                else -> HttpStatusCode.InternalServerError to InternalServerError(cause.message.orEmpty())
            }
            call.respond<ApiError>(status, response)
        }
        status(HttpStatusCode.NotFound) { call, status ->
            if (!call.attributes.contains(RouteEitherHandledKey)) {
                call.respond<ApiError>(status, NotFoundError("Route not found: ${call.request.local.uri}"))
            }
        }
    }
}
