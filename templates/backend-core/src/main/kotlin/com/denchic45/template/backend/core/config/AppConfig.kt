package com.denchic45.template.backend.core.config

import com.typesafe.config.Config
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

private val INSECURE_JWT_SECRETS = setOf(
    "default-secret-key-change-me",
    "change-me",
    "change-me-to-a-long-random-secret",
)

private const val MIN_JWT_SECRET_LENGTH = 32

data class AppConfig(
    val jwt: JwtConfig,
    val database: DbConfig?,
    val env: String = DEFAULT_ENV,
) {
    val isProduction: Boolean
        get() = env.equals("prod", ignoreCase = true) || env.equals("production", ignoreCase = true)

    constructor(config: Config, requireDatabase: Boolean = true) : this(
        jwt = JwtConfig(
            audience = config.getString("jwt.audience"),
            secret = config.getString("jwt.secret"),
        ),
        database = if (requireDatabase) {
            DbConfig(
                url = config.getString("database.url"),
                user = config.getString("database.user"),
                password = config.getString("database.password"),
                maxPoolSize = if (config.hasPath("database.maxPoolSize")) {
                    config.getInt("database.maxPoolSize")
                } else {
                    DbConfig.DEFAULT_MAX_POOL_SIZE
                },
                connectionTimeoutMs = if (config.hasPath("database.connectionTimeoutMs")) {
                    config.getLong("database.connectionTimeoutMs")
                } else {
                    DbConfig.DEFAULT_CONNECTION_TIMEOUT_MS
                },
                migrateOnStart = if (config.hasPath("database.migrateOnStart")) {
                    config.getBoolean("database.migrateOnStart")
                } else {
                    true
                },
            )
        } else {
            null
        },
        env = if (config.hasPath("app.env")) {
            config.getString("app.env")
        } else {
            System.getenv("APP_ENV") ?: DEFAULT_ENV
        },
    ) {
        if (requireDatabase) {
            validateJwtSecret(jwt.secret, isProduction = isProduction)
        }
    }

    companion object {
        const val DEFAULT_ENV = "dev"
    }
}

fun validateJwtSecret(secret: String, isProduction: Boolean) {
    val isWeak = secret.isBlank() ||
        secret in INSECURE_JWT_SECRETS ||
        secret.length < MIN_JWT_SECRET_LENGTH
    if (!isWeak) return

    val message = "JWT_SECRET is missing, uses a default placeholder, or is shorter than $MIN_JWT_SECRET_LENGTH characters."
    if (isProduction) {
        error("$message Set a strong JWT_SECRET in production.")
    } else {
        logger.warn { "$message Do not use this secret in production." }
    }
}

data class JwtConfig(val audience: String, val secret: String)

data class DbConfig(
    val url: String,
    val user: String,
    val password: String,
    val maxPoolSize: Int = DEFAULT_MAX_POOL_SIZE,
    val connectionTimeoutMs: Long = DEFAULT_CONNECTION_TIMEOUT_MS,
    val migrateOnStart: Boolean = true,
) {
    companion object {
        const val DEFAULT_MAX_POOL_SIZE = 10
        const val DEFAULT_CONNECTION_TIMEOUT_MS = 30_000L
    }
}
