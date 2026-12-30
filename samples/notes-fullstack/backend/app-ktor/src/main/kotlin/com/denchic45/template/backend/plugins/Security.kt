package com.denchic45.template.backend.plugins

import com.auth0.jwt.interfaces.Payload
import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.error.InvalidToken
import com.denchic45.template.backend.auth.KtorJwtService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.plugins.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.registerBearerAuthSecurityScheme
import org.koin.ktor.ext.inject

val Payload.userId: Long
    get() = subject?.toLongOrNull()
        ?: throw BadRequestException("Invalid or missing userId in token claim")

fun ApplicationCall.jwtPrincipal(): JWTPrincipal =
    principal<JWTPrincipal>() ?: throw BadRequestException("Missing authentication principal")

val ApplicationCall.userId: Long
    get() = jwtPrincipal().payload.userId

val RoutingContext.userId: Long
    get() = call.userId

fun Application.configureSecurity() {
    val jwtService by inject<KtorJwtService>()

    registerBearerAuthSecurityScheme("bearerAuth", bearerFormat = "JWT", description = "JWT Access Token")

    authentication {
        jwt {
            realm = jwtService.realm
            verifier(jwtService.verifier)
            validate { credential ->
                val id = credential.payload.subject?.toLongOrNull()
                if (id != null) {
                    JWTPrincipal(credential.payload)
                } else {
                    null
                }
            }
            challenge { _, _ ->
                call.respond<ApiError>(HttpStatusCode.Unauthorized, InvalidToken)
            }
        }
    }
}
