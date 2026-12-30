package com.denchic45.template.backend.auth.jwt

import kotlin.time.Instant

data class JwtPayload(
    val userId: Long,
    val expiresAt: Instant
)
