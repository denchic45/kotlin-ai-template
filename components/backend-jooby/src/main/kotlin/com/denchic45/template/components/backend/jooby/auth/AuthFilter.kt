/*
 * @component: jooby-auth-filter
 * @module: components:backend-jooby
 * @targets: jvm
 * @requires: jooby-kotlin, java-jwt, koin-core
 * @dependsOn: jooby-koin, jwt-auth-core
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.jooby.auth

import com.denchic45.template.components.backend.jooby.di.get
import io.jooby.Context
import io.jooby.Route
import io.jooby.StatusCode
import io.jooby.exception.StatusCodeException
import io.jooby.kt.Kooby

class AuthFilter(private val jwtService: JoobyJwtService) : Route.Filter {
    override fun apply(next: Route.Handler): Route.Handler = Route.Handler { ctx ->
        val authHeader = ctx.header("Authorization").valueOrNull()
        val token = authHeader?.removePrefix("Bearer ")?.trim()

        if (token.isNullOrBlank()) {
            throw StatusCodeException(StatusCode.UNAUTHORIZED, "Missing or empty Authorization header")
        }

        val payload = jwtService.verify(token)
            .getOrElse { throw StatusCodeException(StatusCode.UNAUTHORIZED, "Invalid token: ${it.message}") }

        ctx.setAttribute("userId", payload.userId)
        next.apply(ctx)
    }
}

fun Kooby.authenticated(block: Kooby.() -> Unit) {
    routes {
        use(AuthFilter(get<JoobyJwtService>()))
        block()
    }
}

val Context.userId: Long
    get() = getAttribute("userId")
        ?: throw IllegalStateException("userId not set. Did you forget to use AuthFilter?")
