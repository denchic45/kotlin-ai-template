/*
 * @component: pull-to-refresh
 * @module: components:compose
 * @targets: common, android, jvm, ios
 * @requires: compose-foundation, compose-material3, compose-ui
 * @dependsOn: none
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.compose.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun EmptyContent(
    modifier: Modifier = Modifier,
    iconPainter: Painter? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    horizontalPadding: Dp = 16.dp,
    title: @Composable () -> Unit,
    description: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            iconPainter?.let {
                Icon(
                    modifier = Modifier
                        .size(88.dp)
                        .padding(bottom = 8.dp),
                    painter = it,
                    contentDescription = null,
                    tint = iconTint
                )
            }

            ProvideTextStyle(value = MaterialTheme.typography.titleMedium) {
                title()
            }
            description?.let {
                Spacer(Modifier.height(2.dp))
                ProvideTextStyle(value = MaterialTheme.typography.bodyMedium) {
                    it()
                }
            }
            Spacer(Modifier.height(12.dp))
            action?.let {
                it()
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
