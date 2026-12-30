package com.denchic45.template.backend.user

import com.denchic45.template.backend.auth.jwt.authenticated
import com.denchic45.template.backend.auth.jwt.userId
import com.denchic45.template.backend.core.di.inject
import com.denchic45.template.backend.core.util.get
import com.denchic45.template.backend.core.util.routeEither
import io.jooby.kt.Kooby

fun Kooby.userRoutes() {
    val userService by inject<UserService>()

    path("/user") {
        authenticated {
            get {
                routeEither {
                    userService.find(ctx.userId)
                }
            }
        }
    }
}
