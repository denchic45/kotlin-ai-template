package com.denchic45.template.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.denchic45.template.core.presentation.error.UiError
import com.denchic45.template.core.theme.spacing
import com.denchic45.template.core.ui.extension.getStringResource
import com.denchic45.template.resources.Res
import com.denchic45.template.resources.common_action_retry
import org.jetbrains.compose.resources.stringResource

@Composable
fun DefaultLoadingContent(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun DefaultFailedContent(
    error: UiError,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(MaterialTheme.spacing.medium),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = error.title.getStringResource(),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(MaterialTheme.spacing.extraSmall))
            Text(
                text = error.message.getStringResource(),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            onRetry?.let {
                Spacer(Modifier.height(MaterialTheme.spacing.medium))
                Button(onClick = it) {
                    Text(stringResource(Res.string.common_action_retry))
                }
            }
        }
    }
}
