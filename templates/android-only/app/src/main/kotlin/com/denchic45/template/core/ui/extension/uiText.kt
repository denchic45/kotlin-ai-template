package com.denchic45.template.core.ui.extension

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.denchic45.template.core.presentation.model.UiText

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Dynamic -> value
    is UiText.Resource -> stringResource(resId, *args.toTypedArray())
    is UiText.Plural -> pluralStringResource(resId, quantity, *args.toTypedArray())
}

fun UiText.asString(context: Context): String = when (this) {
    is UiText.Dynamic -> value
    is UiText.Resource -> context.getString(resId, *args.toTypedArray())
    is UiText.Plural -> context.resources.getQuantityString(resId, quantity, *args.toTypedArray())
}
