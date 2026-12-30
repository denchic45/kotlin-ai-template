package com.denchic45.template.backend.auth

import arrow.core.raise.Raise
import arrow.core.raise.ensure
import arrow.core.raise.ensureNotNull
import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.error.EmailAlreadyUse
import com.denchic45.template.api.error.InvalidCredentials
import com.denchic45.template.api.error.InvalidRefreshToken
import com.denchic45.template.api.profile.model.LoginRequest
import com.denchic45.template.api.profile.model.RegisterRequest
import com.denchic45.template.api.profile.model.TokensResponse
import com.denchic45.template.backend.core.database.table.RefreshTokenEntity
import com.denchic45.template.backend.core.database.table.UserEntity
import com.denchic45.template.backend.core.database.transaction.dbTransaction
import com.denchic45.template.backend.user.UserRepository
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.uuid.Uuid

class AuthService(
    private val jwtService: JwtService,
    private val userRepository: UserRepository
) {
    companion object {
        private const val ACCESS_TOKEN_TTL_SECONDS = 3600L // 1 hour
    }

    private fun generateTokens(userId: Long): TokensResponse = TokensResponse(
        accessToken = jwtService.generateToken(userId),
        refreshToken = Uuid.random().toString(),
        expiresIn = ACCESS_TOKEN_TTL_SECONDS
    )

    private fun insertRefreshToken(userId: Long, refreshToken: String) {
        RefreshTokenEntity.new {
            this.user = UserEntity[userId]
            this.hash = hashToken(refreshToken)
            this.expiresAt = Clock.System.now().plus(7.days)
        }
    }

    private fun getUserIdByRefreshToken(refreshToken: String): Long? {
        return RefreshTokenEntity.findValidByHash(hashToken(refreshToken))
            ?.takeIf { it.expiresAt > Clock.System.now() }?.user?.id?.value
    }

    context(raise: Raise<ApiError>)
    fun register(request: RegisterRequest): TokensResponse {
        val normalizedEmail = request.email.trim().lowercase()
        raise.ensure(!userRepository.existByEmail(normalizedEmail)) {
            EmailAlreadyUse(normalizedEmail)
        }

        return dbTransaction {
            val user = userRepository.add(
                email = normalizedEmail,
                passwordHash = PasswordHasher.hash(request.password),
                nickname = request.nickname.trim()
            )

            val tokens = generateTokens(user.personality.userId)
            insertRefreshToken(user.personality.userId, tokens.refreshToken)
            tokens
        }
    }

    context(raise: Raise<ApiError>)
    fun login(request: LoginRequest): TokensResponse {
        val normalizedEmail = request.email.trim().lowercase()
        return dbTransaction {
            val user = raise.ensureNotNull(userRepository.findAuthByEmailOrNull(normalizedEmail)) {
                InvalidCredentials
            }
            raise.ensure(PasswordHasher.verify(request.password, user.passwordHash)) {
                InvalidCredentials
            }

            val tokens = generateTokens(user.id)
            insertRefreshToken(user.id, tokens.refreshToken)
            tokens
        }
    }

    context(raise: Raise<ApiError>)
    fun rotateTokens(refreshToken: String): TokensResponse = dbTransaction {
        val userId = raise.ensureNotNull(getUserIdByRefreshToken(refreshToken)) {
            InvalidRefreshToken
        }
        RefreshTokenEntity.deleteByHash(hashToken(refreshToken))
        val newTokens = generateTokens(userId)
        insertRefreshToken(userId, newTokens.refreshToken)

        newTokens
    }

    fun hashToken(token: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(token.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}

private object PasswordHasher {
    private const val ITERATIONS = 65536
    private const val KEY_LENGTH = 256
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"

    fun hash(password: String): String {
        val salt = ByteArray(16).apply { SecureRandom().nextBytes(this) }
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance(ALGORITHM)
        val hash = factory.generateSecret(spec).encoded
        return "$ITERATIONS:${salt.toHex()}:${hash.toHex()}"
    }

    fun verify(password: String, storedHash: String): Boolean {
        val parts = storedHash.split(":")
        if (parts.size != 3) return false
        val iterations = parts[0].toIntOrNull() ?: return false
        val salt = parts[1].hexToByteArray()
        val expectedHash = parts[2].hexToByteArray()

        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, expectedHash.size * 8)
        val factory = SecretKeyFactory.getInstance(ALGORITHM)
        val actualHash = factory.generateSecret(spec).encoded
        return MessageDigest.isEqual(actualHash, expectedHash)
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToByteArray(): ByteArray {
        val len = length
        val data = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            data[i / 2] = ((Character.digit(this[i], 16) shl 4) + Character.digit(this[i + 1], 16)).toByte()
            i += 2
        }
        return data
    }
}
