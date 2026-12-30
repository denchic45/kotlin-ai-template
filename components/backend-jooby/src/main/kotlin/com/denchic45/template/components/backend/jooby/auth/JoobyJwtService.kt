/*
 * @component: jooby-auth-filter
 * @module: components:backend-jooby
 * @targets: jvm
 * @requires: java-jwt
 * @dependsOn: jwt-auth-core
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.backend.jooby.auth

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.auth0.jwt.exceptions.JWTVerificationException
import com.auth0.jwt.interfaces.DecodedJWT
import com.denchic45.template.components.backend.auth.JwtService
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Date
import kotlin.time.Clock
import kotlin.time.toKotlinInstant

class JoobyJwtService(
    jwtSecret: String,
    private val issuer: String = "app-backend",
    private val ttlDays: Long = 1L
) : JwtService {
    private val algorithm = Algorithm.HMAC256(jwtSecret)
    private val verifier = JWT.require(algorithm)
        .withIssuer(issuer)
        .build()

    override fun generateToken(userId: Long): String {
        val now = Instant.now()
        return JWT.create()
            .withIssuer(issuer)
            .withSubject(userId.toString())
            .withIssuedAt(Date.from(now))
            .withExpiresAt(Date.from(now.plus(ttlDays, ChronoUnit.DAYS)))
            .sign(algorithm)
    }

    fun verify(token: String): Result<JwtPayload> = try {
        val decoded: DecodedJWT = verifier.verify(token)
        val userId = decoded.subject?.toLongOrNull()
            ?: return Result.failure(IllegalArgumentException("Invalid user_id in token"))
        val expiresAt = decoded.expiresAt?.toInstant()?.toKotlinInstant()
            ?: return Result.failure(IllegalArgumentException("Missing exp claim"))

        if (expiresAt < Clock.System.now()) {
            return Result.failure(IllegalStateException("Token expired"))
        }

        Result.success(JwtPayload(userId, expiresAt))
    } catch (e: JWTVerificationException) {
        Result.failure(e)
    }

    fun extractUserId(token: String): Long? = verify(token).getOrNull()?.userId
}
