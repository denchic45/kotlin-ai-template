package com.denchic45.template.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

@Composable
expect fun platformColorScheme(
    isDarkTheme: Boolean,
    dynamicColor: Boolean,
    lightColorScheme: ColorScheme,
    darkColorScheme: ColorScheme
): ColorScheme

@Composable
fun AppTheme(
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = platformColorScheme(
        isDarkTheme = isDarkTheme,
        dynamicColor = dynamicColor,
        lightColorScheme = LightColorScheme,
        darkColorScheme = DarkColorScheme
    )

    CompositionLocalProvider(LocalSpacing provides Spacing()) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
