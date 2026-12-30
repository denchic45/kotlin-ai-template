package com.denchic45.template.features.users

import com.denchic45.template.api.error.UserError
import com.denchic45.template.api.error.UserNotFound
import com.denchic45.template.core.presentation.model.UiImage
import com.denchic45.template.core.presentation.model.UiText
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.ic_person_search
import com.denchic45.template.resources.user_error_not_found_msg
import com.denchic45.template.resources.user_error_not_found_title

fun UserError.toUserTitle(): UiText = when (this) {
    is UserNotFound -> UiText.Resource(Res.string.user_error_not_found_title)
}

fun UserError.toUserIcon(): UiImage = when (this) {
    is UserNotFound -> UiImage.Resource(Res.drawable.ic_person_search)
}

fun UserError.toUserMessage(): UiText = when (this) {
    is UserNotFound -> UiText.Resource(Res.string.user_error_not_found_msg)
}