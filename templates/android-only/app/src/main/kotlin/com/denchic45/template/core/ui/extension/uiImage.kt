package com.denchic45.template.core.ui.extension

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.denchic45.template.core.presentation.model.UiImage

@Composable
fun UiImage.rememberPainter(): Painter? = when (this) {
    is UiImage.Resource -> painterResource(resId)
    is UiImage.Named -> null
}
