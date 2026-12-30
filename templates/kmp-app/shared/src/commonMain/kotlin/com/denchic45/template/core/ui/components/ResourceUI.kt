package com.denchic45.template.core.ui.components

import androidx.compose.runtime.Composable
import com.denchic45.template.core.presentation.error.UiError
import com.denchic45.template.core.resource.Resource

@Composable
fun <T> ResourceContent(
    resource: Resource<T>,
    onRetry: (() -> Unit)? = null,
    onLoading: @Composable () -> Unit = { DefaultLoadingContent() },
    onFailed: @Composable (UiError) -> Unit = { DefaultFailedContent(it, onRetry = onRetry) },
    onSuccess: @Composable (T) -> Unit
) {
    when (resource) {
        Resource.Loading -> onLoading()
        is Resource.Failed -> onFailed(resource.error)
        is Resource.Success -> onSuccess(resource.value)
    }
}
