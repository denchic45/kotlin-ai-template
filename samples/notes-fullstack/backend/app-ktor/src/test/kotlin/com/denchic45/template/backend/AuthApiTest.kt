package com.denchic45.template.backend

import arrow.core.Either
import com.denchic45.template.api.error.BadRequestError
import com.denchic45.template.api.error.EmailAlreadyUse
import com.denchic45.template.api.error.InvalidCredentials
import com.denchic45.template.api.error.InvalidRefreshToken
import com.denchic45.template.api.profile.model.LoginRequest
import com.denchic45.template.api.profile.model.RegisterRequest
import com.denchic45.template.api.profile.model.TokensResponse
import com.denchic45.template.api.response.toResult
import com.denchic45.template.backend.test.BaseApiTest
import io.ktor.client.request.*
import io.ktor.http.*
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class AuthApiTest : BaseApiTest() {

    @Nested
    inner class Register {
        @Test
        suspend fun `returns tokens for valid request`() {
            val result = authApi.register(
                RegisterRequest(
                    email = "user@example.com",
                    password = "password123",
                    nickname = "User"
                )
            )

            val tokens = assertIs<Either.Right<TokensResponse>>(result).value
            assertTrue(tokens.accessToken.isNotBlank())
            assertTrue(tokens.refreshToken.isNotBlank())
            assertTrue(tokens.expiresIn > 0)
        }

        @Test
        suspend fun `returns EmailAlreadyUse when email already exists`() {
            val request = RegisterRequest(
                email = "duplicate@example.com",
                password = "password123",
                nickname = "First"
            )
            assertTrue(authApi.register(request).isRight())

            val duplicateResult = authApi.register(
                RegisterRequest(
                    email = "  DUPLICATE@example.com ",
                    password = "other-password",
                    nickname = "Second"
                )
            )

            val error = assertIs<Either.Left<*>>(duplicateResult).value
            assertEquals(EmailAlreadyUse("duplicate@example.com"), error)
        }
    }

    @Nested
    inner class Login {
        @Test
        suspend fun `returns tokens for valid credentials`() {
            registerAndGetTokens(email = "login@example.com", password = "password123")

            val result = authApi.login(
                LoginRequest(
                    email = "login@example.com",
                    password = "password123"
                )
            )

            val tokens = assertIs<Either.Right<TokensResponse>>(result).value
            assertTrue(tokens.accessToken.isNotBlank())
            assertTrue(tokens.refreshToken.isNotBlank())
            assertTrue(tokens.expiresIn > 0)
        }

        @Test
        suspend fun `returns InvalidCredentials for wrong password`() {
            registerAndGetTokens(email = "wrongpass@example.com", password = "password123")

            val result = authApi.login(
                LoginRequest(
                    email = "wrongpass@example.com",
                    password = "wrong-password"
                )
            )

            val error = assertIs<Either.Left<*>>(result).value
            assertEquals(InvalidCredentials, error)
        }

        @Test
        suspend fun `returns InvalidCredentials for unknown email`() {
            val result = authApi.login(
                LoginRequest(
                    email = "unknown@example.com",
                    password = "password123"
                )
            )

            val error = assertIs<Either.Left<*>>(result).value
            assertEquals(InvalidCredentials, error)
        }

        @Test
        suspend fun `returns BadRequestError for malformed JSON`() {
            val response = client.post("/auth/login") {
                contentType(ContentType.Application.Json)
                setBody("{ invalid json }")
            }

            assertEquals(HttpStatusCode.BadRequest, response.status)
            val result = response.toResult<Unit>()
            val error = assertIs<Either.Left<*>>(result).value
            assertIs<BadRequestError>(error)
        }
    }

    @Nested
    inner class RefreshToken {
        @Test
        suspend fun `rotates tokens and invalidates old refresh token`() {
            val initialTokens = registerAndGetTokens(email = "refresh@example.com")

            val refreshResult = authApi.refreshToken(initialTokens.refreshToken)
            val newTokens = assertIs<Either.Right<TokensResponse>>(refreshResult).value
            assertTrue(newTokens.accessToken.isNotBlank())
            assertTrue(newTokens.refreshToken.isNotBlank())
            assertNotEquals(initialTokens.refreshToken, newTokens.refreshToken)

            val reuseResult = authApi.refreshToken(initialTokens.refreshToken)
            val error = assertIs<Either.Left<*>>(reuseResult).value
            assertEquals(InvalidRefreshToken, error)
        }

        @Test
        suspend fun `returns InvalidRefreshToken for unknown token`() {
            val result = authApi.refreshToken("non-existent-refresh-token")

            val error = assertIs<Either.Left<*>>(result).value
            assertEquals(InvalidRefreshToken, error)
        }
    }
}
