package com.denchic45.template.core.ui.extension

import androidx.compose.runtime.Composable
import com.denchic45.template.core.presentation.model.UiText
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun UiText.getStringResource(): String = when (this) {
    is UiText.Dynamic -> value
    is UiText.Resource -> stringResource(res, *args.toTypedArray())
    is UiText.Plural -> pluralStringResource(res, quantity, *args.toTypedArray())
}

suspend fun UiText.getString(): String = when (this) {
    is UiText.Dynamic -> value
    is UiText.Resource -> getString(res, *args.toTypedArray())
    is UiText.Plural -> getPluralString(res, quantity, *args.toTypedArray())
}
