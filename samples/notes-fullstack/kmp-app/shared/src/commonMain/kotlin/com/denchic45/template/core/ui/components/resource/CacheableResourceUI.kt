package com.denchic45.template.core.ui.components.resource

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.denchic45.template.core.presentation.error.UiError
import com.denchic45.template.core.resource.CacheableResource

@Composable
fun <T> CacheableResourceContent(
    resource: CacheableResource<T>,
    content: @Composable (T) -> Unit
) {
    CacheableResourceContent(
        resource = resource,
        dataContent = content
    )
}

@Composable
fun <T> CacheableResourceContent(
    resource: CacheableResource<T>,
    onRetry: (() -> Unit)? = null,
    retrying: Boolean = false,
    loadingContent: @Composable () -> Unit = {
        CircularLoadingBox(
            Modifier.fillMaxSize()
        )
    },
    dataContent: @Composable (T) -> Unit,
    failedContent: @Composable (UiError) -> Unit = { error ->
        DefaultFailedContent(
            error = error,
            isRetrying = retrying,
            onRetry = onRetry
        )
    },
    cachedErrorContent: @Composable BoxScope.(UiError?) -> Unit = { error ->
        DefaultCachedErrorSnackbar(
            error = error,
            onRetry = onRetry,
            retrying = retrying
        )
    }
) {
    Box(modifier = Modifier.fillMaxSize()) {
        when (resource) {
            CacheableResource.Loading -> loadingContent()
            is CacheableResource.Newest -> dataContent(resource.value)
            is CacheableResource.Cached -> dataContent(resource.value)
            is CacheableResource.Failed -> failedContent(resource.error)
        }

        cachedErrorContent((resource as? CacheableResource.Cached)?.error)
    }
}

@Composable
fun <T> CacheableResourceListContent(
    resource: CacheableResource<List<T>>,
    onRetry: (() -> Unit)? = null,
    retrying: Boolean = false,
    loadingContent: @Composable () -> Unit = {
        CircularLoadingBox(Modifier.fillMaxSize())
    },
    dataContent: @Composable (List<T>) -> Unit,
    failedContent: @Composable (UiError) -> Unit = { error ->
        DefaultFailedContent(
            error = error,
            isRetrying = retrying,
            onRetry = onRetry
        )
    },
    cachedErrorContent: @Composable BoxScope.(UiError?) -> Unit = { error ->
        DefaultCachedErrorSnackbar(
            error = error,
            onRetry = onRetry,
            retrying = retrying
        )
    },
    emptyDataContent: @Composable () -> Unit = {}
) {
    Box(modifier = Modifier.fillMaxSize()) {
        val cachedError = (resource as? CacheableResource.Cached)
            ?.takeIf { it.value.isNotEmpty() }
            ?.error

        when (resource) {
            is CacheableResource.Loading -> loadingContent()
            is CacheableResource.Failed -> failedContent(resource.error)
            is CacheableResource.Cached if resource.value.isEmpty() -> failedContent(resource.error)
            is CacheableResource.Cached -> dataContent(resource.value)
            is CacheableResource.Newest if resource.value.isNotEmpty() -> dataContent(resource.value)
            is CacheableResource.Newest -> emptyDataContent()
        }

        cachedErrorContent(cachedError)
    }
}
