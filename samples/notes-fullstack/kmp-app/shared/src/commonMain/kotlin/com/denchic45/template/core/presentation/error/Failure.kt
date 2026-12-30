package com.denchic45.template.core.presentation.error

import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.error.AuthError
import com.denchic45.template.api.error.BadGatewayError
import com.denchic45.template.api.error.BadRequestError
import com.denchic45.template.api.error.FailedValidation
import com.denchic45.template.api.error.InternalServerError
import com.denchic45.template.api.error.InvalidRequest
import com.denchic45.template.api.error.NotFoundError
import com.denchic45.template.api.error.UnknownError
import com.denchic45.template.api.error.UnprocessableEntityError
import com.denchic45.template.api.error.UserError
import com.denchic45.template.api.response.ApiException
import com.denchic45.template.core.network.isNetworkIssue
import com.denchic45.template.core.presentation.model.UiImage
import com.denchic45.template.core.presentation.model.UiText
import com.denchic45.template.features.auth.toAuthIcon
import com.denchic45.template.features.auth.toAuthTitle
import com.denchic45.template.features.users.toUserIcon
import com.denchic45.template.features.users.toUserTitle
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_error_bad_gateway_title
import com.denchic45.template.resources.common_error_bad_request_title
import com.denchic45.template.resources.common_error_internal_server_title
import com.denchic45.template.resources.common_error_invalid_request_title
import com.denchic45.template.resources.common_error_no_connection_title
import com.denchic45.template.resources.common_error_not_found_title
import com.denchic45.template.resources.common_error_timeout_title
import com.denchic45.template.resources.common_error_unknown_title
import com.denchic45.template.resources.common_error_unprocessable_entity_title
import com.denchic45.template.resources.ic_bug_report
import com.denchic45.template.resources.ic_dns
import com.denchic45.template.resources.ic_hourglass_bottom
import com.denchic45.template.resources.ic_search
import com.denchic45.template.resources.ic_warning
import com.denchic45.template.resources.ic_wifi_off
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode


sealed interface Failure

data object NoConnection : Failure

data object Timeout : Failure

data class ApiFailure(
    val error: ApiError
) : Failure {

    val httpStatusCode: HttpStatusCode
        get() = HttpStatusCode.fromValue(error.httpCode.value)
}

data class ThrowableFailure(
    val throwable: Throwable
) : Failure


fun Throwable.asFailure(): Failure = when (this) {
    is FailureException -> failure
    is ApiException -> ApiFailure(error)
    else -> {
        if (isNetworkIssue()) NoConnection
        else ThrowableFailure(this)
    }
}


suspend fun HttpResponse.asFailure(): ApiFailure {
    return ApiFailure(UnknownError(status.value, bodyAsText()))
}

class FailureException(val failure: Failure) : Exception("App failure occurred: $failure")

fun Failure.asThrowable(): Throwable = FailureException(this)


fun Failure.toUiError(
//    onAction: (() -> Unit)? = null,
    localHandler: ((Failure) -> UiError?)? = null
): UiError {
    val defaultUiError = UiError(
        origin = this,
//        onAction = onAction
    )
    return localHandler?.invoke(this) ?: defaultUiError
}

fun Failure.resolveTitle(): UiText {
    return when (this) {
        is NoConnection -> UiText.Resource(Res.string.common_error_no_connection_title)
        Timeout -> UiText.Resource(Res.string.common_error_timeout_title)
        is ApiFailure -> when (val e = this.error) {
            is NotFoundError -> UiText.Resource(Res.string.common_error_not_found_title)
            is UserError -> e.toUserTitle()
            is AuthError -> e.toAuthTitle()
            is BadRequestError.General -> UiText.Resource(Res.string.common_error_bad_request_title)
            is InvalidRequest -> UiText.Resource(Res.string.common_error_invalid_request_title)
            is UnprocessableEntityError -> UiText.Resource(Res.string.common_error_unprocessable_entity_title)
            is BadGatewayError -> UiText.Resource(Res.string.common_error_bad_gateway_title)
            is InternalServerError -> UiText.Resource(Res.string.common_error_internal_server_title)
            is UnknownError -> UiText.Resource(Res.string.common_error_unknown_title)
        }

        is ThrowableFailure -> UiText.Resource(Res.string.common_error_internal_server_title)
    }
}

fun Failure.resolveIcon(): UiImage {
    return when (this) {
        // --- 1. Клиентские системные сбои ---
        NoConnection -> UiImage.Resource(Res.drawable.ic_wifi_off)
        Timeout -> UiImage.Resource(Res.drawable.ic_hourglass_bottom)
        is ThrowableFailure -> UiImage.Resource(Res.drawable.ic_bug_report)

        // --- 2. Разбор серверных ошибок (ApiFailure) ---
        is ApiFailure -> when (val e = this.error) {
            // Маркерные бизнес-интерфейсы
            is AuthError -> e.toAuthIcon()
            is UserError -> e.toUserIcon()
            is NotFoundError -> UiImage.Resource(Res.drawable.ic_search)
            is FailedValidation -> UiImage.Resource(Res.drawable.ic_warning)

            // Системные коды ответов сервера
            is InternalServerError, is BadGatewayError -> UiImage.Resource(Res.drawable.ic_dns)
            is BadRequestError, is UnprocessableEntityError -> UiImage.Resource(Res.drawable.ic_warning)

            // Глобальный фолбэк для неизвестных серверных ошибок
            else -> UiImage.Resource(Res.drawable.ic_warning)
        }
    }
}
