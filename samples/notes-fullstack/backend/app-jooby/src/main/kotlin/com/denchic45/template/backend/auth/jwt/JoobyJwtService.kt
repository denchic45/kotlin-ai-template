package com.denchic45.template.backend.auth.jwt

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.auth0.jwt.exceptions.JWTVerificationException
import com.auth0.jwt.interfaces.DecodedJWT
import com.denchic45.template.backend.auth.JwtService
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.*
import kotlin.time.Clock
import kotlin.time.toKotlinInstant

class JoobyJwtService(jwtSecret: String) : JwtService {
    private val algorithm = Algorithm.HMAC256(jwtSecret)
    private val verifier = JWT.require(algorithm)
        .withIssuer("app-backend")
        .build()

    override fun generateToken(userId: Long): String {
        val now = Instant.now()
        return JWT.create()
            .withIssuer("app-backend")
            .withSubject(userId.toString())
            .withIssuedAt(Date.from(now))
            .withExpiresAt(Date.from(now.plus(1, ChronoUnit.DAYS)))
            .sign(algorithm)
    }

    fun verify(token: String): Result<JwtPayload> {
        return try {
            val decoded: DecodedJWT = verifier.verify(token)
            val userId = decoded.subject.toLongOrNull()
                ?: return Result.failure(Exception("Invalid user_id in token"))
            val expiresAt = decoded.expiresAt?.toInstant()?.toKotlinInstant()
                ?: return Result.failure(Exception("Missing exp claim"))

            if (expiresAt < Clock.System.now()) {
                return Result.failure(Exception("Token expired"))
            }

            Result.success(JwtPayload(userId, expiresAt))
        } catch (e: JWTVerificationException) {
            Result.failure(Exception(e.message))
        }
    }

    fun extractUserId(token: String): Long? = verify(token).getOrNull()?.userId
}