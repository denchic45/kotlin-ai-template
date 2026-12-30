package com.denchic45.template.core.presentation.error

sealed interface ActionErrorDisplayType {
    data class Dialog(val isCancelable: Boolean = true) : ActionErrorDisplayType
    data class Snackbar(val withCloseButton: Boolean = true) : ActionErrorDisplayType
}
