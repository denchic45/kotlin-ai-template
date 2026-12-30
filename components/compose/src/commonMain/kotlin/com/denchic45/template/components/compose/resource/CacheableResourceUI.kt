/*
 * @component: cacheable-resource-ui
 * @module: components:compose
 * @targets: common, android, jvm, ios
 * @requires: compose-foundation, compose-material3, compose-ui
 * @dependsOn: network-bound-resource, pull-to-refresh
 * @docs: components/docs/resource-wrappers.md
 */
package com.denchic45.template.components.compose.resource

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.denchic45.template.components.resource.CacheableResource

@Composable
fun <T, E> CacheableResourceContent(
    resource: CacheableResource<T, E>,
    onRetry: (() -> Unit)? = null,
    retrying: Boolean = false,
    loadingContent: @Composable () -> Unit = { DefaultLoadingContent() },
    dataContent: @Composable (T) -> Unit,
    failedContent: @Composable (E) -> Unit = { error ->
        DefaultFailedContent(
            title = error.toString(),
            isRetrying = retrying,
            onRetry = onRetry
        )
    },
    cachedErrorContent: @Composable BoxScope.(E?) -> Unit = { error ->
        DefaultCachedErrorSnackbar(
            message = error?.toString(),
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
fun <T, E> CacheableResourceListContent(
    resource: CacheableResource<List<T>, E>,
    onRetry: (() -> Unit)? = null,
    retrying: Boolean = false,
    loadingContent: @Composable () -> Unit = { DefaultLoadingContent() },
    dataContent: @Composable (List<T>) -> Unit,
    failedContent: @Composable (E) -> Unit = { error ->
        DefaultFailedContent(
            title = error.toString(),
            isRetrying = retrying,
            onRetry = onRetry
        )
    },
    cachedErrorContent: @Composable BoxScope.(E?) -> Unit = { error ->
        DefaultCachedErrorSnackbar(
            message = error?.toString(),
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

        when {
            resource is CacheableResource.Loading -> loadingContent()
            resource is CacheableResource.Failed -> failedContent(resource.error)
            resource is CacheableResource.Cached && resource.value.isEmpty() -> failedContent(resource.error)
            resource is CacheableResource.Cached -> dataContent(resource.value)
            resource is CacheableResource.Newest && resource.value.isNotEmpty() -> dataContent(resource.value)
            resource is CacheableResource.Newest -> emptyDataContent()
        }

        cachedErrorContent(cachedError)
    }
}
