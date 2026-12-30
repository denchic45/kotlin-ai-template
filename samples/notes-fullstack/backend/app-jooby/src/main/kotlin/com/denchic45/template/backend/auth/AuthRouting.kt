package com.denchic45.template.backend.auth

import com.denchic45.template.api.profile.model.LoginRequest
import com.denchic45.template.api.profile.model.RefreshTokenRequest
import com.denchic45.template.api.profile.model.RegisterRequest
import com.denchic45.template.backend.core.di.inject
import com.denchic45.template.backend.core.util.body
import com.denchic45.template.backend.core.util.routeEither
import io.jooby.kt.Kooby

fun Kooby.authRoutes() {
    path("/auth") {
        val authService by inject<AuthService>()

        post("/register") {
            routeEither {
                val request = ctx.body<RegisterRequest>()
                authService.register(request)
            }
        }

        post("/login") {
            routeEither {
                val request = ctx.body<LoginRequest>()
                authService.login(request)
            }
        }

        post("/refresh") {
            routeEither {
                val request = ctx.body<RefreshTokenRequest>()
                authService.rotateTokens(request.refreshToken)
            }
        }
    }
}
