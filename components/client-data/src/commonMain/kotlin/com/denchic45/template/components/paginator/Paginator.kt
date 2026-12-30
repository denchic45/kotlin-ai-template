/*
 * @component: paginator
 * @module: components:client-data
 * @targets: common, android, jvm, ios
 * @requires: kotlinx-coroutines-core
 * @dependsOn: none
 * @docs: components/docs/paginator.md
 */
package com.denchic45.template.components.paginator

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update

/**
 * Offline-first windowed paginator coordinating local reactive page slices with remote fetching.
 *
 * Compose scroll triggers (`PaginatorEffect`) live in `components:compose`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class Paginator<T>(
    private val pageSize: Int,
    private val observeLocalPages: (activePages: Set<Int>) -> Flow<Map<Int, List<T>>>,
    private val fetchPage: suspend (page: Int) -> Int
) {
    private val activePages = MutableStateFlow<Set<Int>>(emptySet())
    private val _loadedPages = MutableStateFlow<Map<Int, List<T>>>(emptyMap())

    private val isStartReached = MutableStateFlow(false)
    private val isEndReached = MutableStateFlow(false)

    private val appendState = MutableStateFlow<PageState>(PageState.None)
    private val prependState = MutableStateFlow<PageState>(PageState.None)
    private val error = MutableStateFlow<Exception?>(null)

    private val localItemsFlow: Flow<List<T>> = activePages
        .flatMapLatest { pages -> observeLocalPages(pages) }
        .onEach { pages -> _loadedPages.value = pages }
        .map { pageMap ->
            pageMap.keys.sorted().flatMap { pageMap[it].orEmpty() }
        }

    val loadedPages: StateFlow<Map<Int, List<T>>> = _loadedPages.asStateFlow()

    val uiState: Flow<PaginatorUIState<T>> = combine(
        localItemsFlow,
        appendState,
        prependState,
        error
    ) { items, append, prepend, err ->
        when {
            items.isEmpty() && append is PageState.Loading -> PaginatorUIState.Loading
            items.isEmpty() && err != null -> PaginatorUIState.Error(err)
            else -> PaginatorUIState.Content(
                items = items,
                appendState = append,
                prependState = prepend,
                error = err
            )
        }
    }

    suspend fun restart(
        page: Int = 1,
        strategy: FetchStrategy = FetchStrategy.NetworkFirstWithFallback
    ) {
        isStartReached.value = page <= 1
        isEndReached.value = false
        error.value = null
        prependState.value = PageState.None

        when (strategy) {
            FetchStrategy.CacheOnly -> {
                appendState.value = PageState.None
                activePages.value = setOf(page)
            }

            FetchStrategy.StaleWhileRevalidate -> {
                activePages.value = setOf(page)
                appendState.value = PageState.Loading
                try {
                    val count = fetchPage(page)
                    isEndReached.value = count < pageSize
                    appendState.value = PageState.None
                } catch (e: Exception) {
                    appendState.value = PageState.Error(e)
                    error.value = e
                }
            }

            FetchStrategy.NetworkFirstGuarded -> {
                appendState.value = PageState.Loading
                try {
                    val count = fetchPage(page)
                    isEndReached.value = count < pageSize
                    appendState.value = PageState.None
                    activePages.value = setOf(page)
                } catch (e: Exception) {
                    appendState.value = PageState.Error(e)
                    error.value = e
                }
            }

            FetchStrategy.NetworkFirstWithFallback -> {
                appendState.value = PageState.Loading
                try {
                    val count = fetchPage(page)
                    isEndReached.value = count < pageSize
                    appendState.value = PageState.None
                } catch (e: Exception) {
                    appendState.value = PageState.Error(e)
                    error.value = e
                } finally {
                    activePages.value = setOf(page)
                }
            }
        }
    }

    suspend fun refresh() {
        val currentPage = activePages.value.minOrNull() ?: 1
        restart(page = currentPage, strategy = FetchStrategy.NetworkFirstWithFallback)
    }

    suspend fun loadNext() {
        if (appendState.value is PageState.Loading
            || isEndReached.value
            || _loadedPages.value.isEmpty()
            || activePages.value.isEmpty()
        ) return

        val nextPage = (activePages.value.maxOrNull() ?: 0) + 1
        appendState.value = PageState.Loading
        error.value = null

        try {
            val fetchedItemsCount = fetchPage(nextPage)
            isEndReached.value = fetchedItemsCount == 0
            appendState.value = PageState.None
            activePages.update { it + nextPage }
        } catch (e: Exception) {
            appendState.value = PageState.Error(e)
            error.value = e
        }
    }

    suspend fun loadPrevious() {
        if (prependState.value is PageState.Loading
            || isStartReached.value
            || _loadedPages.value.isEmpty()
            || activePages.value.isEmpty()
        ) return

        val prevPage = (activePages.value.minOrNull() ?: 1) - 1
        if (prevPage < 1) {
            isStartReached.value = true
            return
        }
        prependState.value = PageState.Loading
        error.value = null

        try {
            val fetchedItemsCount = fetchPage(prevPage)
            isStartReached.value = fetchedItemsCount == 0
            prependState.value = PageState.None
            activePages.update { it + prevPage }
        } catch (e: Exception) {
            prependState.value = PageState.Error(e)
            error.value = e
        }
    }

    suspend fun retry() {
        if (error.value == null) return
        if (appendState.value is PageState.Error) loadNext()
        if (prependState.value is PageState.Error) loadPrevious()
        if (activePages.value.isEmpty()) restart()
    }

    fun getGlobalIndex(localIndex: Int): Int {
        val minPage = activePages.value.minOrNull() ?: return -1
        return (minPage - 1) * pageSize + localIndex
    }

    fun getLocalIndex(globalIndex: Int): Int {
        val minPage = activePages.value.minOrNull() ?: return -1
        val startOffset = (minPage - 1) * pageSize
        val localIndex = globalIndex - startOffset
        val currentCount = _loadedPages.value.values.sumOf { it.size }
        return if (localIndex in 0 until currentCount) localIndex else -1
    }

    fun getPageByGlobalIndex(globalIndex: Int): Int =
        if (globalIndex < 0) -1 else (globalIndex / pageSize) + 1

    fun getPageByLocalIndex(localIndex: Int): Int =
        getPageByGlobalIndex(getGlobalIndex(localIndex))
}
