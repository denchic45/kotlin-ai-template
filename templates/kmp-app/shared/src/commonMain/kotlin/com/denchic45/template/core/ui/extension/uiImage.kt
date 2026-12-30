package com.denchic45.template.core.ui.extension

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import com.denchic45.template.core.presentation.model.UiImage
import org.jetbrains.compose.resources.painterResource

@Composable
fun UiImage.rememberPainter(): Painter? = when (this) {
    is UiImage.Resource -> painterResource(res)
    is UiImage.Named -> null
}
