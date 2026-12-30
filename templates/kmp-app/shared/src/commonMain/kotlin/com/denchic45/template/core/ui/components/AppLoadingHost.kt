package com.denchic45.template.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.denchic45.template.core.presentation.handlers.LoadingHandler
import com.denchic45.template.core.presentation.handlers.LoadingState
import com.denchic45.template.core.theme.spacing
import com.denchic45.template.core.ui.extension.getStringResource
import org.koin.compose.koinInject

@Composable
fun LoadingHost(loadingHandler: LoadingHandler = koinInject()) {
    val loadingState by loadingHandler.loading.collectAsState()

    when (val state = loadingState) {
        null -> Unit
        LoadingState.Overlay -> Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.3f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        is LoadingState.Dialog -> AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            text = {
                Column(
                    modifier = Modifier.padding(MaterialTheme.spacing.small),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(MaterialTheme.spacing.medium))
                    Text(state.title.getStringResource())
                }
            }
        )
        is LoadingState.Snackbar -> Unit
    }
}
