/*
 * @component: paginator-ui
 * @module: components:compose
 * @targets: common, android, jvm, ios
 * @requires: compose-foundation, compose-material3, compose-ui
 * @dependsOn: paginator
 * @docs: components/docs/paginator.md
 */
package com.denchic45.template.components.compose.paginator

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.denchic45.template.components.paginator.PageState

@Composable
fun AppSectionHeader(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    )
}

@Composable
fun PageStatusItem(
    state: PageState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    errorText: String = "Failed to load",
    retryLabel: String = "Retry"
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        when (state) {
            is PageState.Loading -> CircularProgressIndicator(modifier = Modifier.size(24.dp))
            is PageState.Error -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                TextButton(onClick = onRetry) {
                    Text(retryLabel)
                }
            }
            PageState.None -> Unit
        }
    }
}

fun LazyListScope.prependItem(
    state: LazyListState,
    prependState: PageState,
    onRetry: () -> Unit,
    errorText: String = "Failed to load",
    retryLabel: String = "Retry",
    content: @Composable (PageState) -> Unit = {
        PageStatusItem(state = it, onRetry = onRetry, errorText = errorText, retryLabel = retryLabel)
    }
) {
    item(key = "paginator_prepend") {
        if (state.shouldShowPrepend(prependState)) {
            content(prependState)
        }
    }
}

fun LazyListScope.appendItem(
    state: LazyListState,
    appendState: PageState,
    onRetry: () -> Unit,
    errorText: String = "Failed to load",
    retryLabel: String = "Retry",
    content: @Composable (PageState) -> Unit = {
        PageStatusItem(state = it, onRetry = onRetry, errorText = errorText, retryLabel = retryLabel)
    }
) {
    item(key = "paginator_append") {
        if (state.shouldShowAppend(appendState)) {
            content(appendState)
        }
    }
}

fun LazyGridScope.prependItem(
    state: LazyGridState,
    prependState: PageState,
    onRetry: () -> Unit,
    errorText: String = "Failed to load",
    retryLabel: String = "Retry",
    content: @Composable LazyGridItemScope.(PageState) -> Unit = {
        PageStatusItem(state = it, onRetry = onRetry, errorText = errorText, retryLabel = retryLabel)
    }
) {
    item(key = "paginator_prepend", span = { GridItemSpan(maxLineSpan) }) {
        if (state.shouldShowPrepend(prependState)) {
            content(prependState)
        }
    }
}

fun LazyGridScope.appendItem(
    state: LazyGridState,
    appendState: PageState,
    onRetry: () -> Unit,
    errorText: String = "Failed to load",
    retryLabel: String = "Retry",
    content: @Composable LazyGridItemScope.(PageState) -> Unit = {
        PageStatusItem(state = it, onRetry = onRetry, errorText = errorText, retryLabel = retryLabel)
    }
) {
    item(key = "paginator_append", span = { GridItemSpan(maxLineSpan) }) {
        if (state.shouldShowAppend(appendState)) {
            content(appendState)
        }
    }
}
