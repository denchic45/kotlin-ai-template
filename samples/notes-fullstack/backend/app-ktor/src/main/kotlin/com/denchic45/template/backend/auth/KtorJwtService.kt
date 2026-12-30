package com.denchic45.template.backend.auth

import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import com.denchic45.template.backend.core.config.AppConfig
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Date

class KtorJwtService(private val appConfig: AppConfig) : JwtService {
    val issuer: String = "app-backend"
    val audience: String = appConfig.jwt.audience
    val realm: String = "app-backend-access"
    private val algorithm: Algorithm = Algorithm.HMAC256(appConfig.jwt.secret)

    val verifier: JWTVerifier = JWT.require(algorithm)
        .withIssuer(issuer)
        .withAudience(audience)
        .build()

    override fun generateToken(userId: Long): String {
        val now = Instant.now()
        return JWT.create()
            .withIssuer(issuer)
            .withAudience(audience)
            .withSubject(userId.toString())
            .withIssuedAt(Date.from(now))
            .withExpiresAt(Date.from(now.plus(1, ChronoUnit.DAYS)))
            .sign(algorithm)
    }
}
