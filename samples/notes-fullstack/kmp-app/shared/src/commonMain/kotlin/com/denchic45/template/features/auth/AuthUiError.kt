package com.denchic45.template.features.auth

import com.denchic45.template.api.error.AuthError
import com.denchic45.template.api.error.EmailAlreadyUse
import com.denchic45.template.api.error.InvalidCredentials
import com.denchic45.template.api.error.InvalidRefreshToken
import com.denchic45.template.api.error.InvalidToken
import com.denchic45.template.core.presentation.model.UiImage
import com.denchic45.template.core.presentation.model.UiText
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.auth_error_credentials_msg
import com.denchic45.template.resources.auth_error_session_expired_msg
import com.denchic45.template.resources.auth_error_title
import com.denchic45.template.resources.ic_login
import com.denchic45.template.resources.user_error_email_already_in_use_msg


fun AuthError.toAuthTitle(): UiText = when (this) {
    else -> UiText.Resource(Res.string.auth_error_title)
}

fun AuthError.toAuthIcon(): UiImage = when (this) {
    else -> UiImage.Resource(Res.drawable.ic_login)
}

fun AuthError.toAuthMessage(): UiText = when (this) {
    InvalidToken, InvalidRefreshToken -> UiText.Resource(Res.string.auth_error_session_expired_msg)
    InvalidCredentials -> UiText.Resource(Res.string.auth_error_credentials_msg)
    is EmailAlreadyUse -> UiText.Resource(Res.string.user_error_email_already_in_use_msg)
}