package com.denchic45.template.core.presentation.error

import com.denchic45.template.core.presentation.model.UiImage
import com.denchic45.template.core.presentation.model.UiText
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_retry

enum class ErrorSnackbarDuration {
    SHORT,
    LONG,
    INDEFINITE
}

data class UiError(
    val origin: Failure,
    val message: UiText = origin.getErrorMessage(),
    val title: UiText = origin.resolveTitle(),
    val icon: UiImage = origin.resolveIcon(),
    val actionText: UiText = UiText.Resource(Res.string.common_action_retry),
    val actionDisplayType: ActionErrorDisplayType = origin.resolveDefaultDisplayType(),
)