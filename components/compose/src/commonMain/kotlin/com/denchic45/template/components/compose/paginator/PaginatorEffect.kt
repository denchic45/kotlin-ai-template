/*
 * @component: paginator-ui
 * @module: components:compose
 * @targets: common, android, jvm, ios
 * @requires: compose-foundation, compose-runtime
 * @dependsOn: paginator
 * @docs: components/docs/paginator.md
 */
package com.denchic45.template.components.compose.paginator

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.denchic45.template.components.paginator.PageState
import com.denchic45.template.components.paginator.Paginator

@Composable
fun <T> PaginatorEffect(
    state: LazyListState,
    paginator: Paginator<T>,
    threshold: Int = 5
) {
    val loadNext by remember(state, threshold) {
        derivedStateOf {
            val layoutInfo = state.layoutInfo
            val totalItemsCount = layoutInfo.totalItemsCount
            val lastVisibleItemIndex = (layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) + 1
            totalItemsCount > 0 && totalItemsCount - lastVisibleItemIndex <= threshold
        }
    }

    val loadPrevious by remember(state, threshold) {
        derivedStateOf {
            val layoutInfo = state.layoutInfo
            val firstVisibleItemIndex = layoutInfo.visibleItemsInfo.firstOrNull()?.index ?: 0
            layoutInfo.totalItemsCount > 0 && firstVisibleItemIndex <= threshold
        }
    }

    LaunchedEffect(loadNext) {
        if (loadNext) paginator.loadNext()
    }

    LaunchedEffect(loadPrevious) {
        if (loadPrevious) paginator.loadPrevious()
    }
}

@Composable
fun <T> PaginatorEffect(
    state: LazyGridState,
    paginator: Paginator<T>,
    threshold: Int = 5
) {
    val loadNext by remember(state, threshold) {
        derivedStateOf {
            val layoutInfo = state.layoutInfo
            val totalItemsCount = layoutInfo.totalItemsCount
            val lastVisibleItemIndex = (layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) + 1
            totalItemsCount > 0 && totalItemsCount - lastVisibleItemIndex <= threshold
        }
    }

    val loadPrevious by remember(state, threshold) {
        derivedStateOf {
            val layoutInfo = state.layoutInfo
            val firstVisibleItemIndex = layoutInfo.visibleItemsInfo.firstOrNull()?.index ?: 0
            layoutInfo.totalItemsCount > 0 && firstVisibleItemIndex <= threshold
        }
    }

    LaunchedEffect(loadNext) {
        if (loadNext) paginator.loadNext()
    }

    LaunchedEffect(loadPrevious) {
        if (loadPrevious) paginator.loadPrevious()
    }
}

@Composable
fun LazyListState.shouldShowAppend(appendState: PageState): Boolean {
    val isScrollable by remember(this) {
        derivedStateOf { canScrollForward || canScrollBackward }
    }
    return (appendState is PageState.Loading || appendState is PageState.Error) && isScrollable
}

@Composable
fun LazyListState.shouldShowPrepend(prependState: PageState): Boolean {
    val isScrollable by remember(this) {
        derivedStateOf { canScrollForward || canScrollBackward }
    }
    return (prependState is PageState.Loading || prependState is PageState.Error) && isScrollable
}

@Composable
fun LazyGridState.shouldShowAppend(appendState: PageState): Boolean {
    val isScrollable by remember(this) {
        derivedStateOf { canScrollForward || canScrollBackward }
    }
    return (appendState is PageState.Loading || appendState is PageState.Error) && isScrollable
}

@Composable
fun LazyGridState.shouldShowPrepend(prependState: PageState): Boolean {
    val isScrollable by remember(this) {
        derivedStateOf { canScrollForward || canScrollBackward }
    }
    return (prependState is PageState.Loading || prependState is PageState.Error) && isScrollable
}
