package com.denchic45.template.core.presentation.error

import com.denchic45.template.core.presentation.model.UiImage
import com.denchic45.template.core.presentation.model.UiText
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_error_unknown_title

data class UiError(
    val title: UiText,
    val message: UiText,
    val icon: UiImage? = null,
    val actionDisplayType: ActionErrorDisplayType = ActionErrorDisplayType.Snackbar(),
    val origin: Failure? = null
)

fun Failure.toUiError(localHandler: ((Failure) -> UiError?)? = null): UiError {
    localHandler?.invoke(this)?.let { return it }
    val msg = when (this) {
        is Failure.Unknown -> message
        is Failure.ThrowableFailure -> cause.message.orEmpty()
    }.ifBlank { "Unexpected error" }

    return UiError(
        title = UiText.Resource(Res.string.common_error_unknown_title),
        message = UiText.Dynamic(msg),
        origin = this
    )
}
