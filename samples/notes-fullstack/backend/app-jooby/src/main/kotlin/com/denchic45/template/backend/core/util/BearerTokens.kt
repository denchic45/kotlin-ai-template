package com.denchic45.template.backend.core.util

import io.jooby.Context
import io.jooby.exception.UnauthorizedException

val Context.bearerToken: String
    get() {
        val authHeader = header("Authorization").valueOrNull()
        return authHeader?.removePrefix("Bearer ") ?: throw UnauthorizedException("Bearer token is missing")
    }