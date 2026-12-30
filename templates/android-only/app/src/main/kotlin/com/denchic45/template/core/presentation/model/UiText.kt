package com.denchic45.template.core.presentation.model

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes

sealed interface UiText {
    data class Dynamic(val value: String) : UiText

    data class Resource(
        @param:StringRes val resId: Int,
        val args: List<Any> = emptyList()
    ) : UiText {
        constructor(@StringRes resId: Int, vararg formatArgs: Any) : this(resId, formatArgs.toList())
    }

    data class Plural(
        @param:PluralsRes val resId: Int,
        val quantity: Int,
        val args: List<Any> = emptyList()
    ) : UiText {
        constructor(@PluralsRes resId: Int, quantity: Int, vararg formatArgs: Any) :
            this(resId, quantity, formatArgs.toList())
    }
}
