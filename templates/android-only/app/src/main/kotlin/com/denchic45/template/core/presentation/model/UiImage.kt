package com.denchic45.template.core.presentation.model

import androidx.annotation.DrawableRes

sealed interface UiImage {
    data class Resource(@param:DrawableRes val resId: Int) : UiImage
    data class Named(val name: String) : UiImage
}
