package com.denchic45.template.core.presentation.handlers

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow

private enum class RefreshTrigger { Initial, PullToRefresh, Retry }

interface RefreshHandler {
    val isRefreshing: StateFlow<Boolean>
    val isRetrying: StateFlow<Boolean>

    fun onRefresh()
    fun onRetry()
    fun <T> Flow<T>.bindToRefresh(): Flow<T>
}

class RefreshHandlerImpl : RefreshHandler {
    private val _updateTrigger = Channel<RefreshTrigger>(Channel.CONFLATED)
    private val updateTrigger: Flow<RefreshTrigger> = _updateTrigger.receiveAsFlow()

    private val _isRefreshing = MutableStateFlow(false)
    override val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isRetrying = MutableStateFlow(false)
    override val isRetrying: StateFlow<Boolean> = _isRetrying.asStateFlow()

    override fun onRefresh() {
        _isRefreshing.value = true
        _updateTrigger.trySend(RefreshTrigger.PullToRefresh)
    }

    override fun onRetry() {
        _isRetrying.value = true
        _updateTrigger.trySend(RefreshTrigger.Retry)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun <T> Flow<T>.bindToRefresh(): Flow<T> = updateTrigger
        .onStart { emit(RefreshTrigger.Initial) }
        .flatMapLatest { this }
        .onEach { resetStates() }
        .catch { error ->
            resetStates()
            throw error
        }

    private fun resetStates() {
        _isRefreshing.value = false
        _isRetrying.value = false
    }
}
