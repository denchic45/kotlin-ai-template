/*
 * @component: jooby-utils
 * @module: components:backend-jooby
 * @targets: jvm
 * @requires: jooby-kotlin
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.jooby.util

import io.jooby.Context
import io.jooby.exception.UnauthorizedException

val Context.bearerToken: String
    get() {
        val authHeader = header("Authorization").valueOrNull()
        return authHeader?.removePrefix("Bearer ")?.trim()?.takeIf { it.isNotEmpty() }
            ?: throw UnauthorizedException("Bearer token is missing")
    }
