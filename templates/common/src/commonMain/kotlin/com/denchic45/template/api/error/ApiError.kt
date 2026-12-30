package com.denchic45.template.api.error

import io.ktor.http.HttpStatusCode
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface ApiError {
    val httpCode: HttpStatusCode
    val message: String
}

@Serializable
data class UnknownError(val httpCodeValue: Int, override val message: String) : ApiError {
    override val httpCode: HttpStatusCode
        get() = HttpStatusCode.fromValue(httpCodeValue)
}

@Serializable
sealed interface BadRequestError : ApiError {
    override val httpCode: HttpStatusCode get() = HttpStatusCode.BadRequest

    companion object {
        operator fun invoke(message: String): BadRequestError = General(message)
    }

    @Serializable
    @SerialName("bad_request")
    data class General(override val message: String) : BadRequestError
}

@Serializable
sealed interface UnprocessableEntityError : ApiError {
    override val httpCode: HttpStatusCode get() = HttpStatusCode.UnprocessableEntity
}

@Serializable
sealed interface NotFoundError : ApiError {
    override val httpCode: HttpStatusCode get() = HttpStatusCode.NotFound

    companion object {
        operator fun invoke(message: String): NotFoundError = General(message)
    }

    @Serializable
    @SerialName("not_found")
    data class General(override val message: String) : NotFoundError
}

@Serializable
@SerialName("internal_server_error")
data class InternalServerError(override val message: String = "Internal Server Error") : ApiError {
    override val httpCode: HttpStatusCode get() = HttpStatusCode.InternalServerError
}

@Serializable
data class FieldViolation(
    val field: String,
    val code: String,
    val message: String,
)

@Serializable
sealed class FailedValidation : ApiError {
    override val httpCode: HttpStatusCode get() = HttpStatusCode.BadRequest
}

@Serializable
@SerialName("invalid_request")
data class InvalidRequest(
    val violations: List<FieldViolation>,
) : FailedValidation() {
    override val message: String = "Request has invalid fields"
}

@Serializable
sealed class BadGatewayError : ApiError {
    override val httpCode: HttpStatusCode get() = HttpStatusCode.BadGateway
}
