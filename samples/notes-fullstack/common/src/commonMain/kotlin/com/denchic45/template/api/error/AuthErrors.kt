package com.denchic45.template.api.error

import io.ktor.http.HttpStatusCode
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

sealed interface AuthError : ApiError

@Serializable
sealed interface UnauthorizedError : AuthError {
    override val httpCode: HttpStatusCode get() = HttpStatusCode.Unauthorized
}

@SerialName("invalid_token")
@Serializable
data object InvalidToken : UnauthorizedError, AuthError {
    override val message = "The token is invalid or expired."
}

@SerialName("invalid_refresh_token")
@Serializable
data object InvalidRefreshToken : UnauthorizedError, AuthError {
    override val message = "The refresh token is invalid or expired."
}

@SerialName("invalid_credentials")
@Serializable
data object InvalidCredentials : UnauthorizedError, AuthError {
    override val message = "Invalid email or password."
}

@SerialName("user_already_exists")
@Serializable
data class EmailAlreadyUse(val email: String) : BadRequestError, AuthError {
    override val message = "User with email $email already exists."
}