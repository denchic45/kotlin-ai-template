package com.denchic45.template.core.presentation.error

import com.denchic45.template.api.error.ApiError
import com.denchic45.template.api.error.AuthError
import com.denchic45.template.api.error.BadGatewayError
import com.denchic45.template.api.error.BadRequestError
import com.denchic45.template.api.error.InternalServerError
import com.denchic45.template.api.error.InvalidRequest
import com.denchic45.template.api.error.NotFoundError
import com.denchic45.template.api.error.UnknownError
import com.denchic45.template.api.error.UnprocessableEntityError
import com.denchic45.template.api.error.UserError
import com.denchic45.template.core.presentation.model.UiText
import com.denchic45.template.features.auth.toAuthMessage
import com.denchic45.template.features.users.toUserMessage
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_error_bad_gateway_msg
import com.denchic45.template.resources.common_error_bad_request_format
import com.denchic45.template.resources.common_error_internal_server_msg
import com.denchic45.template.resources.common_error_invalid_request_msg
import com.denchic45.template.resources.common_error_not_found_msg
import com.denchic45.template.resources.common_error_unknown_code_format
import com.denchic45.template.resources.common_error_unprocessable_entity_msg


fun ApiError.toApiErrorMessage(): UiText = when (this) {
    is AuthError -> this.toAuthMessage()
    is UserError -> this.toUserMessage()

    is InternalServerError -> UiText.Resource(Res.string.common_error_internal_server_msg)
    is InvalidRequest -> UiText.Resource(Res.string.common_error_invalid_request_msg)
    is BadRequestError -> UiText.Resource(Res.string.common_error_bad_request_format, listOf(message))
    is NotFoundError -> UiText.Resource(Res.string.common_error_not_found_msg)
    is UnprocessableEntityError -> UiText.Resource(Res.string.common_error_unprocessable_entity_msg)
    is BadGatewayError -> UiText.Resource(Res.string.common_error_bad_gateway_msg)

    is UnknownError -> UiText.Resource(Res.string.common_error_unknown_code_format, listOf(this.httpCodeValue))
}
