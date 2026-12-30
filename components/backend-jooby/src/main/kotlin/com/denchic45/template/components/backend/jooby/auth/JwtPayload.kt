/*
 * @component: jooby-auth-filter
 * @module: components:backend-jooby
 * @targets: jvm
 * @requires: java-jwt
 * @dependsOn: jwt-auth-core
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.jooby.auth

import kotlin.time.Instant

data class JwtPayload(
    val userId: Long,
    val expiresAt: Instant
)
